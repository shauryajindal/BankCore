package com.bankcore.entity;

import com.bankcore.entity.Enums.BeneficiaryStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Getter
@Setter
@Table(uniqueConstraints = {
        @UniqueConstraint(
                name="uk_customer_beneficiary_account",
                columnNames={"customer_id","beneficiary_account_id"}
        )
})
public class Beneficiary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="customer_id",nullable=false)
    @NotNull
    private Customer customer;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="beneficiary_account_id",nullable=false)
    @NotNull
    private BankAccount beneficiaryBankAccount;

    @NotBlank
    @Column(nullable=false,length=50)
    @Size(max=50)
    private String nickname;

    @Enumerated(EnumType.STRING)
    @NotNull
    @Column(nullable=false)
    private BeneficiaryStatus beneficiaryStatus=BeneficiaryStatus.ACTIVE;

    @NotNull
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @NotNull
    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public static Beneficiary create(
            Customer customer,
            BankAccount account,
            String nickname
    ) {
        Beneficiary beneficiary = new Beneficiary();

        beneficiary.customer = customer;
        beneficiary.beneficiaryBankAccount = account;
        beneficiary.nickname = nickname;
        beneficiary.beneficiaryStatus = BeneficiaryStatus.ACTIVE;

        return beneficiary;
    }

    public void reactivate(String nickname) {
        this.nickname = nickname;
        this.beneficiaryStatus = BeneficiaryStatus.ACTIVE;
    }

    public void rename(String nickname) {
        this.nickname = nickname;
    }

    public void deactivate() {
        this.beneficiaryStatus = BeneficiaryStatus.INACTIVE;
    }
}
