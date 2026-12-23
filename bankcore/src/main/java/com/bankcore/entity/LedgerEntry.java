package com.bankcore.entity;

import com.bankcore.entity.Enums.EntryType;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.Check;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Check(constraints = "amount>0")
public class LedgerEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="bank_transaction_id",nullable=false)
    @NotNull
    private Transaction transaction;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="ledger_account_id",nullable=false)
    @NotNull
    private LedgerAccount ledgerAccount;

    @Column(nullable=false,precision=19,scale=2)
    @NotNull
    @DecimalMin(value="0.01")
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @NotNull
    @Column(nullable=false)
    private EntryType entryType;

    @NotNull
    @Column(nullable=false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }
}
