package com.bankcore.repository;

import com.bankcore.entity.LedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {
    List<LedgerEntry> findByTransactionId(Long transactionId);
    List<LedgerEntry> findByLedgerAccountId(Long ledgerAccountId);
    List<LedgerEntry> findByLedgerAccountIdOrderByCreatedAtDesc(Long ledgerAccountId);
    boolean existsByTransactionId(Long transactionId);
    boolean existsByLedgerAccountId(Long ledgerAccountId);
}
