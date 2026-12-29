package com.bankcore.service;

import com.bankcore.dto.request.AccountOpeningRequest;
import com.bankcore.dto.response.AccountResponse;
import com.bankcore.entity.BankAccount;
import com.bankcore.entity.Customer;
import com.bankcore.entity.Enums.AccountStatus;
import com.bankcore.entity.Enums.ActorType;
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
    private final AuditLogService auditLogService;
    public BankAccountService(
            BankAccountRepository bankAccountRepository,
            CustomerRepository customerRepository,
            LedgerAccountRepository ledgerAccountRepository,
            @Value("${bankcore.accounts.daily-limit}")
            BigDecimal dailyLimit,
            @Value("${bankcore.accounts.yearly-limit}")
            BigDecimal yearlyLimit,
            AuditLogService auditLogService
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
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AccountResponse open(
            long customerId,
            AccountOpeningRequest request
    ){
        Customer customer=customerRepository.findByIdForUpdate(customerId)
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

        BankAccount saved =
                bankAccountRepository.saveAndFlush(bankAccount);

        auditLogService.record(
                customerId,
                ActorType.valueOf(customer.getRole().name()),
                "ACCOUNT_OPENED",
                "BANK_ACCOUNT",
                saved.getId(),
                "Bank account opened"
        );

        return toResponse(saved);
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

    @Transactional
    public AccountResponse freeze(long accountId,long adminId){
        Customer customer =lockAccountOwner(accountId);
        BankAccount account=lockAccount(accountId);

        if(account.getAccountStatus()!=AccountStatus.ACTIVE){
            throw new ResourceAlreadyExistsException(
                    "Only active accounts can be frozen"
            );
        }
        account.setAccountStatus(AccountStatus.FROZEN);
        auditLogService.record(
                adminId,
                ActorType.ADMIN,
                "ACCOUNT_FROZEN",
                "BANK_ACCOUNT",
                account.getId(),
                "Account frozen by administrator"
        );
        bankAccountRepository.flush();
        return toResponse(account);
    }

    @Transactional
    public AccountResponse reactivate(long accountId,long adminId){
        Customer customer=lockAccountOwner(accountId);
        BankAccount account=lockAccount(accountId);
        if (account.getAccountStatus() != AccountStatus.FROZEN) {
            throw new ResourceAlreadyExistsException(
                    "Only frozen accounts can be reactivated"
            );
        }

        if (customer.getCustomerStatus() != CustomerStatus.ACTIVE
                || customer.getKycStatus() != KycStatus.VERIFIED) {
            throw new ResourceAlreadyExistsException(
                    "Reactivation requires an active customer with verified KYC"
            );
        }

        account.setAccountStatus(AccountStatus.ACTIVE);
        auditLogService.record(
                adminId,
                ActorType.ADMIN,
                "ACCOUNT_REACTIVATED",
                "BANK_ACCOUNT",
                account.getId(),
                "Account reactivated by administrator"
        );
        bankAccountRepository.flush();

        return toResponse(account);
    }

    @Transactional
    public AccountResponse closeMyAccount(
            long customerId,
            long accountId
    ) {
        Customer customer = customerRepository
                .findByIdForUpdate(customerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Customer not found")
                );

        if (customer.getCustomerStatus() != CustomerStatus.ACTIVE) {
            throw new ResourceAlreadyExistsException(
                    "Account closure requires an active customer"
            );
        }

        BankAccount account = lockAccount(accountId);

        if (account.getCustomer().getId().longValue() != customerId) {
            throw new ResourceNotFoundException("Account not found");
        }

        AccountStatus status = account.getAccountStatus();

        if (status != AccountStatus.ACTIVE
                && status != AccountStatus.PENDING_KYC) {
            throw new ResourceAlreadyExistsException(
                    "Only active or pending-KYC accounts can be closed"
            );
        }

        if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new ResourceAlreadyExistsException(
                    "Account balance must be zero before closure"
            );
        }

        account.setAccountStatus(AccountStatus.CLOSED);
        account.getLedgerAccount().setActive(false);

        auditLogService.record(
                customerId,
                ActorType.valueOf(customer.getRole().name()),
                "ACCOUNT_CLOSED",
                "BANK_ACCOUNT",
                account.getId(),
                "Zero-balance account closed"
        );

        bankAccountRepository.flush();

        return toResponse(account);
    }




    private Customer lockAccountOwner(long accountId){
        Long customerId=bankAccountRepository
                .findCustomerIdByAccountId(accountId)
                .orElseThrow(()-> new ResourceNotFoundException("Account not found"));
        return customerRepository
                .findByIdForUpdate(customerId)
                .orElseThrow(()->new ResourceNotFoundException("Customer not found"));

    }
    private BankAccount lockAccount(long accountId){
        return bankAccountRepository.findByIdForUpdate(accountId)
                .orElseThrow(()->new ResourceNotFoundException("Account not found"));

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
