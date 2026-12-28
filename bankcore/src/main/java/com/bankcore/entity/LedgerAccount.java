package com.bankcore.entity;

import com.bankcore.entity.Enums.AccountCategory;
import com.bankcore.entity.Enums.NormalBalance;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor(access= AccessLevel.PROTECTED)
@Entity
public class LedgerAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @NotNull
    @Column(length = 20,nullable = false)
    private AccountCategory accountCategory;

    @Enumerated(EnumType.STRING)
    @NotNull
    @Column(length = 20,nullable = false)
    private NormalBalance normalBalance;

    @Column(length=100,nullable = false)
    @Size(min=1, max=100)
    @NotBlank
    private String accountName;

    @Column(length=50,unique=true,nullable=false)
    @Size(min=1,max=50)
    @NotBlank
    private String accountCode;

    @Column(length=10,nullable=false)
    private boolean active=true;

    @Column(updatable=false,nullable=false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate(){
        this.createdAt = Instant.now();
    }

    public static LedgerAccount createCustomerAccount(String accountCode){
        LedgerAccount ledgerAccount = new LedgerAccount();

        ledgerAccount.setAccountCode(accountCode);
        ledgerAccount.setAccountCategory(AccountCategory.CUSTOMER);
        ledgerAccount.normalBalance=NormalBalance.CREDIT;
        ledgerAccount.accountName="Customer debit account";
        ledgerAccount.active=true;

        return ledgerAccount;
    }

    public static LedgerAccount createSystemCash() {
        LedgerAccount account = new LedgerAccount();

        account.accountCategory = AccountCategory.SYSTEM;
        account.normalBalance = NormalBalance.DEBIT;
        account.accountName = "Simulated cash";
        account.accountCode = "SYSTEM_CASH";
        account.active = true;

        return account;
    }

}
