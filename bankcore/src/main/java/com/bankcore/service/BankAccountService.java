package com.bankcore.service;

import com.bankcore.dto.request.AccountOpeningRequest;
import com.bankcore.dto.response.AccountResponse;
import com.bankcore.entity.BankAccount;
import com.bankcore.entity.Customer;
import com.bankcore.entity.Enums.AccountStatus;
import com.bankcore.entity.Enums.CustomerStatus;
import com.bankcore.entity.Enums.KycStatus;
import com.bankcore.entity.LedgerAccount;
import com.bankcore.exception.ResourceAlreadyExistsException;
import com.bankcore.exception.ResourceNotFoundException;
import com.bankcore.repository.BankAccountRepository;
import com.bankcore.repository.CustomerRepository;
import com.bankcore.repository.LedgerAccountRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

@Service
public class BankAccountService {

    private final BankAccountRepository bankAccountRepository;
    private final CustomerRepository customerRepository;
    private final LedgerAccountRepository ledgerAccountRepository;
    private final BigDecimal dailyLimit;
    private final BigDecimal yearlyLimit;
    public BankAccountService(
            BankAccountRepository bankAccountRepository,
            CustomerRepository customerRepository,
            LedgerAccountRepository ledgerAccountRepository,
            @Value("${bankcore.accounts.daily-limit}")
            BigDecimal dailyLimit,
            @Value("${bankcore.accounts.yearly-limit}")
            BigDecimal yearlyLimit
            ) {

        if(dailyLimit.signum()<=0
                    || yearlyLimit.compareTo(dailyLimit)<0
                    || dailyLimit.stripTrailingZeros().scale()>2
                    ||yearlyLimit.stripTrailingZeros().scale()>2
                    || yearlyLimit.compareTo(
                            new BigDecimal("99999999999999999.99"))>0
        ){
            throw new IllegalArgumentException("Invalid account transaction limits");
            }
        this.bankAccountRepository = bankAccountRepository;
        this.customerRepository = customerRepository;
        this.ledgerAccountRepository = ledgerAccountRepository;
        this.dailyLimit = dailyLimit;
        this.yearlyLimit = yearlyLimit;
    }

    @Transactional
    public AccountResponse open(
            long customerId,
            AccountOpeningRequest request
    ){
        Customer customer=customerRepository.findById(customerId)
                .orElseThrow(()->new ResourceNotFoundException("Customer not found"));

        if(customer.getCustomerStatus()!= CustomerStatus.ACTIVE){
            throw new ResourceAlreadyExistsException(
                    "Account opening requires an active customer account"
            );
        }

        KycStatus kycStatus=customer.getKycStatus();
        if(kycStatus!=KycStatus.PENDING && kycStatus!=KycStatus.VERIFIED){
            throw new ResourceAlreadyExistsException(
                    "Submit kyc before opening an account"
            );
        }

        AccountStatus accountStatus=kycStatus==KycStatus.VERIFIED?
                AccountStatus.ACTIVE:AccountStatus.PENDING_KYC;

        LedgerAccount ledgerAccount=LedgerAccount.createCustomerAccount(
                "CUSTOMER-"+ UUID.randomUUID()
        );

        ledgerAccountRepository.saveAndFlush(ledgerAccount);


        String accountNumber=String.format(
                Locale.ROOT,
                "%020d",
                ledgerAccount.getId()
        );

        BankAccount bankAccount=BankAccount.open(
                customer,
                request.accountType(),
                accountStatus,
                accountNumber,
                ledgerAccount,
                dailyLimit,
                yearlyLimit
        );

        return toResponse(bankAccountRepository.saveAndFlush(bankAccount));
    }

    @Transactional
    public Page<AccountResponse> getMyAccounts(
            long customerId,
            int page,
            int size
    ){
        PageRequest pageRequest = PageRequest.of(
                Math.max(page,0),
                Math.min(Math.max(size,1),100),
                Sort.by("id").descending()
        );

        return bankAccountRepository
                .findByCustomerId(customerId,pageRequest)
                .map(this::toResponse);
    }

    @Transactional
    public AccountResponse getMyAccount(
            long customerId,
            long accountId
    ){
        BankAccount account=bankAccountRepository
                .findByIdAndCustomerId(accountId,customerId)
                .orElseThrow(()->new ResourceNotFoundException("Account not found"));

        return toResponse(account);
    }

    private AccountResponse toResponse(BankAccount account) {
        return new AccountResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getAccountType(),
                account.getAccountStatus(),
                account.getBalance(),
                account.getDailyTransactionLimit(),
                account.getYearlyTransactionLimit(),
                account.getCreatedAt()
        );
    }

}
