package com.bankcore.service;

import com.bankcore.dto.response.AccountActivityResponse;
import com.bankcore.dto.response.AccountStatementResponse;
import com.bankcore.entity.BankAccount;
import com.bankcore.entity.Enums.EntryType;
import com.bankcore.entity.LedgerEntry;
import com.bankcore.entity.Transaction;
import com.bankcore.exception.ResourceNotFoundException;
import com.bankcore.repository.BankAccountRepository;
import com.bankcore.repository.LedgerEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AccountStatementService {

    private final BankAccountRepository bankAccountRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    @Transactional(readOnly = true,
    isolation= Isolation.REPEATABLE_READ)
    public Page<AccountActivityResponse> getAccountActivity(
            long customerId,
            long accountId,
            int page,
            int size
    ){
        BankAccount account =findOwnedAccount(customerId, accountId);

        PageRequest pageRequest = PageRequest.of(
                Math.max(page,0),
                boundedSize(size),
                Sort.by(Sort.Order.desc("transaction.completedAt"),
                Sort.Order.desc("id"))
        );
        return ledgerEntryRepository.findActivity(
                account.getLedgerAccount().getId(),
                pageRequest
        ).map(this::toActivity);
    }

    @Transactional(isolation= Isolation.REPEATABLE_READ,
    readOnly = true)
    public AccountStatementResponse getStatement(
            long customerId,
            long accountId,
            Instant from,
            Instant to,
            int page,
            int size
    ){
        if (from == null || to == null || !from.isBefore(to)) {
            throw badRequest("'from' must be earlier than 'to'");
        }
        if (Duration.between(from, to)
                .compareTo(Duration.ofDays(366)) > 0) {
            throw badRequest("Statement period cannot exceed 366 days");
        }
        BankAccount account = findOwnedAccount(customerId, accountId);
        Long ledgerId = account.getLedgerAccount().getId();

        BigDecimal openingCredits = ledgerEntryRepository.sumBefore(
                ledgerId, EntryType.CREDIT, from
        );

        BigDecimal openingDebits = ledgerEntryRepository.sumBefore(
                ledgerId, EntryType.DEBIT, from
        );

        BigDecimal openingBalance =
                openingCredits.subtract(openingDebits);

        BigDecimal credits = ledgerEntryRepository.sumDuring(
                ledgerId, EntryType.CREDIT, from, to
        );

        BigDecimal debits = ledgerEntryRepository.sumDuring(
                ledgerId, EntryType.DEBIT, from, to
        );

        BigDecimal closingBalance =
                openingBalance.add(credits).subtract(debits);

        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                boundedSize(size),
                Sort.by(
                        Sort.Order.asc("transaction.completedAt"),
                        Sort.Order.asc("id")
                )
        );

        Page<AccountActivityResponse> entries =
                ledgerEntryRepository.findStatementEntries(
                        ledgerId, from, to, pageable
                ).map(this::toActivity);

        return new AccountStatementResponse(
                account.getAccountNumber(),
                from,
                to,
                openingBalance,
                credits,
                debits,
                closingBalance,
                entries
        );

    }

    private BankAccount findOwnedAccount(
            long customerId,
            long accountId
    ) {
        return bankAccountRepository
                .findByIdAndCustomerId(accountId, customerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Account not found")
                );
    }

    private AccountActivityResponse toActivity(LedgerEntry entry) {
        Transaction transaction = entry.getTransaction();

        return new AccountActivityResponse(
                entry.getId(),
                transaction.getTransactionReference(),
                transaction.getTransactionType(),
                entry.getEntryType(),
                entry.getAmount(),
                transaction.getDescription(),
                transaction.getCompletedAt()
        );
    }

    private int boundedSize(int size) {
        return Math.min(Math.max(size, 1), 100);
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }
}
