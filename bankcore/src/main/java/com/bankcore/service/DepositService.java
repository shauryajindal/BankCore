package com.bankcore.service;

import com.bankcore.dto.request.DepositRequest;
import com.bankcore.dto.response.TransactionResponse;
import com.bankcore.entity.*;
import com.bankcore.entity.Enums.*;
import com.bankcore.exception.ResourceAlreadyExistsException;
import com.bankcore.exception.ResourceNotFoundException;
import com.bankcore.repository.*;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class DepositService {
    private final BigDecimal MAX_BALANCE=new BigDecimal("99999999999999999.99");
    private final CustomerRepository customerRepository;
    private final BankAccountRepository bankAccountRepository;
    private final LedgerAccountRepository ledgerAccountRepository;
    private final TransactionRepository transactionRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final AuditLogService auditLogService;
    private final OutboxService outboxService;

    @Transactional(
            isolation = Isolation.READ_COMMITTED,
            rollbackFor = Exception.class
    )
    public TransactionResponse deposit(
            long adminId,
            DepositRequest request,
            String idempotencyKey
    ){

        if(idempotencyKey==null || idempotencyKey.isBlank()
        || idempotencyKey.length()>50){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Idempotency Key length should be between 1 and 50 characters");
        }

        Long customerId=bankAccountRepository
                .findCustomerIdByAccountId(request.accountId())
                .orElseThrow(this::accountNotFound);

        Customer customer = customerRepository
                .findByIdForUpdate(customerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Customer not found")
                );

        var existing=transactionRepository
                .findByCustomerIdAndIdempotencyKey(customerId, idempotencyKey);

        if(existing.isPresent()){
            Transaction previous=existing.get();
            verifyReplay(previous,request,adminId);
            if(previous.getStatus()!=TransactionStatus.COMPLETED){
                throw conflict("Transaction is not completed");
            }
            return toResponse(previous);
        }

        BankAccount bankAccount=bankAccountRepository
                .findByIdForUpdate(request.accountId()).orElseThrow(this::accountNotFound);

       requireEligibleCustomer(customer);
       requireEligibleAccount(bankAccount);

       LedgerAccount cash=ledgerAccountRepository
               .findByAccountCode("SYSTEM_CASH")
               .orElseThrow(()->
                       new IllegalStateException("System ledger cash has not been provisioned"));

       if(!cash.isActive()
       || cash.getAccountCategory()!=AccountCategory.SYSTEM
       || cash.getNormalBalance()!=NormalBalance.DEBIT){
            throw new IllegalStateException("Invalid system cash ledger configuration");
       }

       BigDecimal amount=request.amount().setScale(2);
       BigDecimal newBalance=bankAccount.getBalance().add(amount);

       if(newBalance.compareTo(MAX_BALANCE)>0){
           throw conflict("Account maximum balance limit exceeded");
       }

       Transaction transaction=Transaction.createDeposit(
               customer,
               bankAccount,
               amount,
               request.description(),
               idempotencyKey,
               adminId
       );
       transactionRepository.saveAndFlush(transaction);

       ledgerEntryRepository.saveAll(
               List.of(
                       LedgerEntry.create(
                               transaction,
                               cash,
                               amount,
                               EntryType.DEBIT
                       ),
                       LedgerEntry.create(
                               transaction,
                               bankAccount.getLedgerAccount(),
                               amount,
                               EntryType.CREDIT
                       )
               )
       );
       bankAccount.setBalance(newBalance);
       transaction.markCompleted(Instant.now());
        auditLogService.record(
                adminId,
                ActorType.ADMIN,
                "DEPOSIT_COMPLETED",
                "TRANSACTION",
                transaction.getId(),
                "Simulated cash deposit posted"
        );

       outboxService.recordCompleted(transaction);
       transactionRepository.flush();
       return toResponse(transaction);
    }

    private void verifyReplay(
            Transaction previous,
            DepositRequest request,
            Long adminId
    ){
        boolean matches=
                previous.getTransactionType()== TransactionType.DEPOSIT
                        &&
                        Objects.equals(
                        previous.getInitiatedByCustomerId(),
                        adminId
                )
                        && previous.getDestinationBankAccount().getId()
                        .equals(request.accountId())
                        && previous.getAmount()
                        .compareTo(request.amount()) == 0
                        && Objects.equals(
                        previous.getDescription(),
                        request.description()
                );

        if(!matches){
            throw conflict("Idempotency key was already used for another request");
        }
    }


    private ResourceNotFoundException accountNotFound() {
        return new ResourceNotFoundException("Account not found");
    }

    private ResourceAlreadyExistsException conflict(String message) {
        return new ResourceAlreadyExistsException(message);
    }

    private TransactionResponse toResponse(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getTransactionReference(),
                transaction.getTransactionType(),
                transaction.getStatus(),
                null,
                transaction.getDestinationBankAccount().getAccountNumber(),
                transaction.getAmount(),
                transaction.getDescription(),
                transaction.getCreatedAt(),
                transaction.getCompletedAt()
        );
    }
    private void requireEligibleCustomer(Customer customer) {
        if(customer.getCustomerStatus()!= CustomerStatus.ACTIVE
                || customer.getKycStatus()!= KycStatus.VERIFIED){
            throw conflict("Both customers must be active with verified kyc");
        }
    }

    private void requireEligibleAccount(BankAccount account) {
        if(account.getAccountStatus()!= AccountStatus.ACTIVE
                || !account.getLedgerAccount().isActive()
                || account.getLedgerAccount().getNormalBalance()
                != NormalBalance.CREDIT
        ){
            throw conflict("Account is not eligible for deposits");
        }
    }
}
