package com.bankcore.entity;

import com.bankcore.entity.Enums.TransactionStatus;
import com.bankcore.entity.Enums.TransactionType;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor(access= AccessLevel.PROTECTED)
@Entity
@Table(name="bank_transaction",
        uniqueConstraints = {
        @UniqueConstraint(
                name="uk_customer_idempotency_key",
                columnNames={"customer_id","idempotency_key"}
        )
        })
@Check(constraints =
        "((transaction_type = 'DEPOSIT' " +
                "AND source_account_id IS NULL " +
                "AND destination_account_id IS NOT NULL) " +

                "OR " +

                "(transaction_type = 'WITHDRAWAL' " +
                "AND source_account_id IS NOT NULL " +
                "AND destination_account_id IS NULL) " +

                "OR " +

                "(transaction_type = 'TRANSFER' " +
                "AND source_account_id IS NOT NULL " +
                "AND destination_account_id IS NOT NULL)) " +

                "AND (source_account_id IS NULL " +
                "OR destination_account_id IS NULL " +
                "OR source_account_id <> destination_account_id) " +

                "AND amount > 0"
)
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false,length = 10)
    @NotNull
    private TransactionType transactionType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false,length = 10)
    @NotNull
    private TransactionStatus status=TransactionStatus.PENDING;

    @NotBlank
    @Column(nullable = false,length = 30,unique=true)
    @Size(max = 30)
    private String transactionReference;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="customer_id", nullable=false)
    @NotNull
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="source_account_id")
    private BankAccount sourceBankAccount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="destination_account_id")
    private BankAccount destinationBankAccount;

    @Column(name = "beneficiary_id", updatable = false)
    private Long beneficiaryId;

    @Column(nullable = false, precision = 19, scale = 2)
    @NotNull
    @DecimalMin(value="0.01")
    private BigDecimal amount;

    @Column(name = "initiated_by_customer_id")
    private Long initiatedByCustomerId;

    @Column(length = 150)
    @Size(max=150)
    private String description;

    @NotBlank
    @Column(nullable = false,length = 50)
    @Size(max=50)
    private String idempotencyKey;

    @Column(nullable = false,updatable = false)
    @NotNull
    private Instant createdAt;


    private Instant completedAt;

    @PrePersist
    protected void onCreate(){
        createdAt = Instant.now();
    }

    public static Transaction createTransfer(
            Customer customer,
            BankAccount source,
            BankAccount destination,
            BigDecimal amount,
            String description,
            String idempotencyKey
    ) {
        Transaction transaction = new Transaction();

        transaction.customer = customer;
        transaction.sourceBankAccount = source;
        transaction.destinationBankAccount = destination;
        transaction.transactionType = TransactionType.TRANSFER;
        transaction.status = TransactionStatus.PROCESSING;
        transaction.transactionReference = UUID.randomUUID().toString();
        transaction.amount = amount;
        transaction.description = description;
        transaction.idempotencyKey = idempotencyKey;
        transaction.initiatedByCustomerId = customer.getId();

        return transaction;
    }

    public void markCompleted(Instant completedAt) {
        if (status != TransactionStatus.PROCESSING) {
            throw new IllegalStateException(
                    "Only processing transactions can be completed"
            );
        }

        this.status = TransactionStatus.COMPLETED;
        this.completedAt = completedAt;
    }

    public static Transaction createDeposit(
            Customer customer,
            BankAccount destination,
            BigDecimal amount,
            String description,
            String idempotencyKey,
            long adminId
    ) {
        Transaction transaction = new Transaction();

        transaction.customer = customer;
        transaction.initiatedByCustomerId = adminId;
        transaction.destinationBankAccount = destination;
        transaction.sourceBankAccount = null;
        transaction.transactionType = TransactionType.DEPOSIT;
        transaction.status = TransactionStatus.PROCESSING;
        transaction.transactionReference = UUID.randomUUID().toString();
        transaction.amount = amount;
        transaction.description = description;
        transaction.idempotencyKey = idempotencyKey;

        return transaction;
    }

    public static Transaction createWithdrawal(
            Customer customer,
            BankAccount source,
            BigDecimal amount,
            String description,
            String idempotencyKey
    ) {
        Transaction transaction = new Transaction();

        transaction.customer = customer;
        transaction.initiatedByCustomerId = customer.getId();
        transaction.sourceBankAccount = source;
        transaction.destinationBankAccount = null;
        transaction.transactionType = TransactionType.WITHDRAWAL;
        transaction.status = TransactionStatus.PROCESSING;
        transaction.transactionReference = UUID.randomUUID().toString();
        transaction.amount = amount;
        transaction.description = description;
        transaction.idempotencyKey = idempotencyKey;

        return transaction;
    }
}
