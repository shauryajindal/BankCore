package com.bankcore.service;

import com.bankcore.dto.request.BeneficiaryPaymentRequest;
import com.bankcore.dto.request.TransferRequest;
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
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class TransferService {

    private static final BigDecimal MAX_BALANCE=
            new BigDecimal("99999999999999999.99");

    private final CustomerRepository customerRepository;
    private final BankAccountRepository bankAccountRepository;
    private final TransactionRepository transactionRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final BeneficiaryRepository beneficiaryRepository;
    private final FraudRuleService fraudRuleService;
    private final AuditLogService auditLogService;
    private final OutboxService outboxService;

    @Transactional(
            isolation= Isolation.READ_COMMITTED,
            rollbackFor=Exception.class
    )
    public TransactionResponse transfer(
            long customerId,
            String idempotencyKey,
            TransferRequest request
    ) {
        return performTransfer(
                customerId,
                idempotencyKey,
                request,
                null
        );
    }

    private TransactionResponse performTransfer(
            long customerId,
            String idempotencyKey,
            TransferRequest transferRequest,
            Long beneficiaryId
    ){
        if(idempotencyKey==null
        || idempotencyKey.isBlank()
        || idempotencyKey.length()>50){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idempotency-Key must contain 1 to 50 characters"
            );
        }

        long sourceAccountId =transferRequest.sourceAccountId();
        Long sourceOwnerId=bankAccountRepository
                .findCustomerIdByAccountId(sourceAccountId)
                .orElseThrow(this::accountNotFound);

        if(sourceOwnerId.longValue()!=customerId){
            throw accountNotFound();
        }

        long destinationAccountId=bankAccountRepository
                .findIdByAccountNumber(transferRequest.destinationAccountNumber())
                .orElseThrow(this::accountNotFound);

        if(destinationAccountId== sourceAccountId){
            throw conflict("source and destination accounts must differ");
        }

        long destinationOwnerId=bankAccountRepository
                .findCustomerIdByAccountId(destinationAccountId)
                .orElseThrow(this::accountNotFound);

        // IMP-> Always lock the customers in ascending id order

        long firstCustomerId=Math.min(customerId, destinationOwnerId);
        long secondCustomerId=Math.max(customerId, destinationOwnerId);

        Customer firstCustomer=lockCustomer(firstCustomerId);
        Customer secondCustomer=secondCustomerId==firstCustomerId?
                firstCustomer:lockCustomer(secondCustomerId);

        var existing =transactionRepository.
                findByCustomerIdAndIdempotencyKey(
                        customerId,
                        idempotencyKey
                );

        if(existing.isPresent()){
            Transaction previous=existing.get();
            verifyReplay(previous,transferRequest);
            if (!Objects.equals(
                    previous.getBeneficiaryId(),
                    beneficiaryId
            )) {
                throw conflict(
                        "Idempotency key was used for a different payment route"
                );
            }

            if(previous.getStatus()!=TransactionStatus.COMPLETED){
                throw conflict("Transaction is not completed");
            }
            return toResponse(previous);
        }
        if (beneficiaryId != null) {
            Beneficiary beneficiary = beneficiaryRepository
                    .findByIdAndCustomerId(beneficiaryId, customerId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Beneficiary not found"
                            )
                    );

            if (beneficiary.getBeneficiaryStatus()
                    != BeneficiaryStatus.ACTIVE) {
                throw conflict("Beneficiary is inactive");
            }

            if (!beneficiary.getBeneficiaryBankAccount().getAccountNumber()
                    .equals(transferRequest.destinationAccountNumber())) {
                throw conflict("Beneficiary destination has changed");
            }
        }

        BankAccount firstAccount=lockBankAccount(Math.min(sourceAccountId,destinationAccountId));
        BankAccount secondAccount=lockBankAccount(Math.max(sourceAccountId,destinationAccountId));

        BankAccount source=firstAccount.getId().longValue()== sourceAccountId ?firstAccount:secondAccount;
        BankAccount destination=firstAccount.getId().longValue()==destinationAccountId?firstAccount:secondAccount;

        requireEligibleCustomer(firstCustomer);
        requireEligibleCustomer(secondCustomer);
        requireEligibleAccount(source);
        requireEligibleAccount(destination);

        BigDecimal amount= transferRequest.amount().setScale(2);
        if(source.getBalance().compareTo(amount)<0){
            throw conflict("Insufficient balance");
        }
        BigDecimal destinationBalance=destination.getBalance().add(amount);

        if(destinationBalance.compareTo(MAX_BALANCE)>0){
            throw conflict("Destination balance limit exceeded");
        }

        Instant completedAt=Instant.now();
        enforceLimits(source,amount,completedAt);
        fraudRuleService.checkOutgoing(
                customerId,
                amount,
                completedAt
        );
        Customer sender=firstCustomer.getId().longValue()==customerId?firstCustomer:secondCustomer;

        Transaction transaction=Transaction.createTransfer(
                sender,
                source,
                destination,
                amount,
                transferRequest.description(),
                idempotencyKey
        );
        transaction.setBeneficiaryId(beneficiaryId);

        transactionRepository.saveAndFlush(transaction);

        ledgerEntryRepository.saveAll(
                List.of(
                        LedgerEntry.create(
                                transaction,
                                source.getLedgerAccount(),
                                amount,
                                EntryType.DEBIT
                        ),
                        LedgerEntry.create(
                                transaction,
                                destination.getLedgerAccount(),
                                amount,
                                EntryType.CREDIT
                        )
                )
        );

        source.setBalance(source.getBalance().subtract(amount));
        destination.setBalance(destinationBalance);
        transaction.markCompleted(completedAt);
        auditLogService.record(
                customerId,
                ActorType.valueOf(sender.getRole().name()),
                beneficiaryId==null?"TRANSFER COMPLETED":"BENEFICIARY_PAYMENT COMPLETED",
                "TRANSACTION",
                transaction.getId(),
                "Internal transfer processed"
        );
        outboxService.recordCompleted(transaction);
        transactionRepository.flush();
        return toResponse(transaction);



    }

    @Transactional(
            isolation = Isolation.READ_COMMITTED,
            rollbackFor = Exception.class
    )
    public TransactionResponse payBeneficiary(
            long customerId,
            String idempotencyKey,
            BeneficiaryPaymentRequest request
    ) {
        String destinationAccountNumber = beneficiaryRepository
                .findAccountNumberByIdAndCustomerId(
                        request.beneficiaryId(),
                        customerId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Beneficiary not found"
                        )
                );

        TransferRequest transferRequest = new TransferRequest(
                request.sourceAccountId(),
                destinationAccountNumber,
                request.amount(),
                request.description()
        );

        return performTransfer(
                customerId,
                idempotencyKey,
                transferRequest,
                request.beneficiaryId()
        );
    }

    private Customer lockCustomer(long id){
        return customerRepository.findByIdForUpdate(id)
                .orElseThrow(()->new ResourceNotFoundException("Customer not found"));
    }

    private BankAccount lockBankAccount(long id){
        return bankAccountRepository.findByIdForUpdate(id)
                .orElseThrow(this::accountNotFound);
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
            throw conflict("Account is not eligible for transfers");
        }
    }

    private void enforceLimits(
            BankAccount source,
            BigDecimal amount,
            Instant now
    ){
        LocalDate today=now.atZone(ZoneOffset.UTC).toLocalDate();

        Instant dayStart=today.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant dayEnd=today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        LocalDate firstDayOfYear=LocalDate.of(today.getYear(),1,1);
        Instant yearStart=firstDayOfYear.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant yearEnd=firstDayOfYear.plusYears(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        BigDecimal dailyUsed=
                transactionRepository.sumCompletedOutGoingAmount(source.getId(),dayStart,dayEnd);
        BigDecimal yearlyUsed=
                transactionRepository.sumCompletedOutGoingAmount(source.getId(),yearStart,yearEnd);

        if(dailyUsed.add(amount)
                .compareTo(source.getDailyTransactionLimit())>0){
            throw conflict("Daily transaction limit exceeded");
        }

        if(yearlyUsed.add(amount)
        .compareTo(source.getYearlyTransactionLimit())>0){
            throw conflict("Yearly transaction limit exceeded");
        }
    }

    private void verifyReplay(
            Transaction previous,
            TransferRequest transferRequest
    ){
        boolean matches=
                previous.getTransactionType()== TransactionType.TRANSFER
                &&
                previous.getSourceBankAccount().getId().equals(transferRequest.sourceAccountId())
                &&
                previous.getDestinationBankAccount().getAccountNumber()
                        .equals(transferRequest.destinationAccountNumber())
                &&
                previous.getAmount().compareTo(transferRequest.amount())==0
                &&
                Objects.equals(
                        previous.getDescription(),
                        transferRequest.description()
                );

        if(!matches){
            throw conflict("Idempotency key was already used for another request");
        }
    }
    private TransactionResponse toResponse(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getTransactionReference(),
                transaction.getTransactionType(),
                transaction.getStatus(),
                transaction.getSourceBankAccount().getId(),
                transaction.getDestinationBankAccount().getAccountNumber(),
                transaction.getAmount(),
                transaction.getDescription(),
                transaction.getCreatedAt(),
                transaction.getCompletedAt()
        );
    }

    private ResourceNotFoundException accountNotFound() {
        return new ResourceNotFoundException("Account not found");
    }

    private ResourceAlreadyExistsException conflict(String message) {
        return new ResourceAlreadyExistsException(message);
    }

}
