package com.bankcore.service;

import com.bankcore.dto.request.WithdrawalRequest;
import com.bankcore.dto.response.TransactionResponse;
import com.bankcore.entity.BankAccount;
import com.bankcore.entity.Customer;
import com.bankcore.entity.LedgerAccount;
import com.bankcore.entity.LedgerEntry;
import com.bankcore.entity.Transaction;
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
public class WithdrawalService {

    private final CustomerRepository customerRepository;
    private final BankAccountRepository bankAccountRepository;
    private final LedgerAccountRepository ledgerAccountRepository;
    private final TransactionRepository transactionRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final FraudRuleService fraudRuleService;
    private final AuditLogService auditLogService;
    private final OutboxService outboxService;

    @Transactional(
            isolation = Isolation.READ_COMMITTED,
            rollbackFor = Exception.class
    )
    public TransactionResponse withdraw(
            long customerId,
            String idempotencyKey,
            WithdrawalRequest request
    ) {
        if (idempotencyKey == null
                || idempotencyKey.isBlank()
                || idempotencyKey.length() > 50) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idempotency-Key must contain 1 to 50 characters"
            );
        }

        Customer customer = customerRepository
                .findByIdForUpdate(customerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Customer not found")
                );

        var existing = transactionRepository
                .findByCustomerIdAndIdempotencyKey(
                        customerId,
                        idempotencyKey
                );

        if (existing.isPresent()) {
            Transaction previous = existing.get();

            boolean matches =
                    previous.getTransactionType()
                            == TransactionType.WITHDRAWAL
                            && previous.getSourceBankAccount().getId()
                            .equals(request.accountId())
                            && previous.getAmount()
                            .compareTo(request.amount()) == 0
                            && Objects.equals(
                            previous.getDescription(),
                            request.description()
                    );

            if (!matches) {
                throw conflict(
                        "Idempotency key was already used for another request"
                );
            }

            if (previous.getStatus() != TransactionStatus.COMPLETED) {
                throw conflict("Transaction is not completed");
            }

            return toResponse(previous);
        }

        // Check ownership before locking an account.
        Long ownerId = bankAccountRepository
                .findCustomerIdByAccountId(request.accountId())
                .orElseThrow(this::accountNotFound);

        if (ownerId.longValue() != customerId) {
            throw accountNotFound();
        }

        BankAccount account = bankAccountRepository
                .findByIdForUpdate(request.accountId())
                .orElseThrow(this::accountNotFound);

        if (customer.getCustomerStatus() != CustomerStatus.ACTIVE
                || customer.getKycStatus() != KycStatus.VERIFIED
                || account.getAccountStatus() != AccountStatus.ACTIVE
                || !account.getLedgerAccount().isActive()
                || account.getLedgerAccount().getNormalBalance()
                != NormalBalance.CREDIT) {
            throw conflict("Account is not eligible for withdrawals");
        }

        BigDecimal amount = request.amount().setScale(2);

        if (account.getBalance().compareTo(amount) < 0) {
            throw conflict("Insufficient funds");
        }

        Instant completedAt = Instant.now();

        enforceLimits(account, amount, completedAt);

        fraudRuleService.checkOutgoing(
                customerId,
                amount,
                completedAt
        );

        LedgerAccount cash = ledgerAccountRepository
                .findByAccountCode("SYSTEM_CASH")
                .orElseThrow(() ->
                        new IllegalStateException(
                                "System cash ledger has not been provisioned"
                        )
                );

        if (!cash.isActive()
                || cash.getAccountCategory() != AccountCategory.SYSTEM
                || cash.getNormalBalance() != NormalBalance.DEBIT) {
            throw new IllegalStateException(
                    "Invalid system cash ledger configuration"
            );
        }

        Transaction transaction = Transaction.createWithdrawal(
                customer,
                account,
                amount,
                request.description(),
                idempotencyKey
        );

        transactionRepository.saveAndFlush(transaction);

        ledgerEntryRepository.saveAll(List.of(
                LedgerEntry.create(
                        transaction,
                        account.getLedgerAccount(),
                        amount,
                        EntryType.DEBIT
                ),
                LedgerEntry.create(
                        transaction,
                        cash,
                        amount,
                        EntryType.CREDIT
                )
        ));

        account.setBalance(account.getBalance().subtract(amount));
        transaction.markCompleted(completedAt);

        auditLogService.record(
                customerId,
                ActorType.valueOf(customer.getRole().name()),
                "WITHDRAWAL_COMPLETED",
                "TRANSACTION",
                transaction.getId(),
                "Simulated cash withdrawal posted"
        );

        outboxService.recordCompleted(transaction);

        transactionRepository.flush();

        return toResponse(transaction);
    }

    private void enforceLimits(
            BankAccount account,
            BigDecimal amount,
            Instant now
    ) {
        LocalDate today = now.atZone(ZoneOffset.UTC).toLocalDate();

        Instant dayStart = today.atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        Instant dayEnd = today.plusDays(1)
                .atStartOfDay(ZoneOffset.UTC).toInstant();

        LocalDate firstDayOfYear =
                LocalDate.of(today.getYear(), 1, 1);

        Instant yearStart = firstDayOfYear
                .atStartOfDay(ZoneOffset.UTC).toInstant();

        Instant yearEnd = firstDayOfYear.plusYears(1)
                .atStartOfDay(ZoneOffset.UTC).toInstant();

        BigDecimal dailyUsed =
                transactionRepository.sumCompletedOutGoingAmount(
                        account.getId(), dayStart, dayEnd
                );

        BigDecimal yearlyUsed =
                transactionRepository.sumCompletedOutGoingAmount(
                        account.getId(), yearStart, yearEnd
                );

        if (dailyUsed.add(amount)
                .compareTo(account.getDailyTransactionLimit()) > 0) {
            throw conflict("Daily transaction limit exceeded");
        }

        if (yearlyUsed.add(amount)
                .compareTo(account.getYearlyTransactionLimit()) > 0) {
            throw conflict("Yearly transaction limit exceeded");
        }
    }

    private TransactionResponse toResponse(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getTransactionReference(),
                transaction.getTransactionType(),
                transaction.getStatus(),
                transaction.getSourceBankAccount().getId(),
                null,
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