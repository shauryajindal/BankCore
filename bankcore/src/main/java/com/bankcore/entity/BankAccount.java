package com.bankcore.entity;

import com.bankcore.entity.Enums.AccountStatus;
import com.bankcore.entity.Enums.AccountType;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Check(constraints =
        "balance >= 0 AND daily_transaction_limit > 0 AND yearly_transaction_limit > 0")

public class BankAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="customer_id",nullable=false)
    @NotNull
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @NotNull
    @Column(nullable = false, length = 20)
    private AccountType accountType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @NotNull
    private AccountStatus accountStatus=AccountStatus.PENDING_KYC;

    @Column(nullable = false, unique = true, length = 20)
    @NotBlank(message = "Account number is required")
    private String accountNumber;

    @Column(nullable = false, precision = 19, scale = 2)
    @DecimalMin(value = "0.00", inclusive = true,message="Balance cannot be negative")
    @NotNull
    private BigDecimal balance=BigDecimal.ZERO;

    @OneToOne(fetch=FetchType.LAZY,cascade={CascadeType.PERSIST,CascadeType.MERGE})
    @JoinColumn(name="ledger_account_id",nullable=false,unique=true)
    private LedgerAccount ledgerAccount;

    @Column(nullable = false, precision = 19, scale = 2)
    @DecimalMin(value = "0.01", inclusive = true,message="dailyTransactionLimit cannot be negative")
    @NotNull
    private BigDecimal dailyTransactionLimit;

    @Column(nullable = false, precision = 19, scale = 2)
    @DecimalMin(value = "0.01", inclusive = true,message="yearlyTransactionLimit cannot be negative")
    @NotNull
    private BigDecimal yearlyTransactionLimit;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;


    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public static BankAccount open(
            Customer customer,
            AccountType accountType,
            AccountStatus accountStatus,
            String accountNumber,
            LedgerAccount ledgerAccount,
            BigDecimal dailyTransactionLimit,
            BigDecimal yearlyTransactionLimit
    ){
        BankAccount bankAccount = new BankAccount();

        bankAccount.ledgerAccount = ledgerAccount;
        bankAccount.customer = customer;
        bankAccount.accountType = accountType;
        bankAccount.accountStatus = accountStatus;
        bankAccount.accountNumber = accountNumber;
        bankAccount.yearlyTransactionLimit = yearlyTransactionLimit;
        bankAccount.dailyTransactionLimit = dailyTransactionLimit;
        bankAccount.balance=BigDecimal.ZERO;

        return bankAccount;
    }


}
