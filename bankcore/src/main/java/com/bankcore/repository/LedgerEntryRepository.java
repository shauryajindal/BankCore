package com.bankcore.repository;

import com.bankcore.entity.Enums.EntryType;
import com.bankcore.entity.LedgerEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {
    List<LedgerEntry> findByTransactionId(Long transactionId);
    List<LedgerEntry> findByLedgerAccountId(Long ledgerAccountId);
    List<LedgerEntry> findByLedgerAccountIdOrderByCreatedAtDesc(Long ledgerAccountId);
    boolean existsByTransactionId(Long transactionId);
    boolean existsByLedgerAccountId(Long ledgerAccountId);

    @EntityGraph(attributePaths = "transaction")
    @Query("""
     select e from LedgerEntry e
     where e.ledgerAccount.id=:ledgerId
     and e.transaction.status=com.bankcore.entity.Enums.TransactionStatus.COMPLETED
""")
    Page<LedgerEntry> findActivity(
            @Param("ledgerId") Long ledgerid,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "transaction")
    @Query("""
    select e from LedgerEntry e
    where e.ledgerAccount.id=:ledgerId
    and e.transaction.status=com.bankcore.entity.Enums.TransactionStatus.COMPLETED
    and e.transaction.completedAt>=:from
    and e.transaction.completedAt<:to
""")
    Page<LedgerEntry> findStatementEntries(
            @Param("ledgerId") Long ledgerId,
            @Param("from") Instant from,
            @Param("to")Instant to,
            Pageable pageable
    );

    @Query("""
        select coalesce(sum(e.amount), 0)
        from LedgerEntry e
        where e.ledgerAccount.id = :ledgerId
          and e.entryType = :entryType
          and e.transaction.status =
              com.bankcore.entity.Enums.TransactionStatus.COMPLETED
          and e.transaction.completedAt < :before
""")
    BigDecimal sumBefore(
            @Param("ledgerId") Long ledgerId,
            @Param("entryType")EntryType entryType,
            @Param("before") Instant before
            );


    @Query("""
        select coalesce(sum(e.amount), 0)
        from LedgerEntry e
        where e.ledgerAccount.id = :ledgerId
          and e.entryType = :entryType
          and e.transaction.status =
              com.bankcore.entity.Enums.TransactionStatus.COMPLETED
          and e.transaction.completedAt >= :from
          and e.transaction.completedAt < :to
        """)
    BigDecimal sumDuring(
            @Param("ledgerId") Long ledgerId,
            @Param("entryType")EntryType entryType,
            @Param("before") Instant before,
            @Param("to") Instant to
    );
}
