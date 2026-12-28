package com.bankcore.entity;

import com.bankcore.entity.Enums.EntryType;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Immutable
@Check(constraints = "amount > 0")
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "bank_transaction_id",
            nullable = false,
            updatable = false
    )
    @NotNull
    private Transaction transaction;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "ledger_account_id",
            nullable = false,
            updatable = false
    )
    @NotNull
    private LedgerAccount ledgerAccount;

    @Column(
            nullable = false,
            precision = 19,
            scale = 2,
            updatable = false
    )
    @NotNull
    @DecimalMin("0.01")
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    @NotNull
    private EntryType entryType;

    @Column(nullable = false, updatable = false)
    @NotNull
    private Instant createdAt;

    public static LedgerEntry create(
            Transaction transaction,
            LedgerAccount ledgerAccount,
            BigDecimal amount,
            EntryType entryType
    ) {
        LedgerEntry entry = new LedgerEntry();

        entry.transaction = transaction;
        entry.ledgerAccount = ledgerAccount;
        entry.amount = amount;
        entry.entryType = entryType;

        return entry;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }
}