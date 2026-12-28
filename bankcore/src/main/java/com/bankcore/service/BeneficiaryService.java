package com.bankcore.service;

import com.bankcore.dto.request.BeneficiaryRequest;
import com.bankcore.dto.response.BeneficiaryResponse;
import com.bankcore.entity.BankAccount;
import com.bankcore.entity.Beneficiary;
import com.bankcore.entity.Customer;
import com.bankcore.entity.Enums.*;
import com.bankcore.exception.ResourceAlreadyExistsException;
import com.bankcore.exception.ResourceNotFoundException;
import com.bankcore.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BeneficiaryService {

    private final CustomerRepository customerRepository;
    private final BankAccountRepository bankAccountRepository;
    private final BeneficiaryRepository beneficiaryRepository;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BeneficiaryResponse add(
            long customerId,
            BeneficiaryRequest request
    ) {
        Customer customer = lockCustomer(customerId);

        BankAccount destination = bankAccountRepository
                .findByAccountNumber(request.accountNumber())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Recipient account not found"
                        )
                );

        if (destination.getCustomer().getId().longValue()
                == customerId) {
            throw conflict(
                    "Use direct transfers between your own accounts"
            );
        }

        if (destination.getAccountStatus() != AccountStatus.ACTIVE) {
            throw conflict("Recipient account is not active");
        }

        Beneficiary beneficiary = beneficiaryRepository
                .findByCustomerIdAndBeneficiaryBankAccountId(
                        customerId,
                        destination.getId()
                )
                .orElse(null);

        if (beneficiary == null) {
            beneficiary = Beneficiary.create(
                    customer,
                    destination,
                    request.nickname().strip()
            );
        } else {
            if (beneficiary.getBeneficiaryStatus()
                    == BeneficiaryStatus.ACTIVE) {
                throw conflict("Beneficiary already exists");
            }

            beneficiary.reactivate(request.nickname().strip());
        }

        return toResponse(
                beneficiaryRepository.saveAndFlush(beneficiary)
        );
    }

    @Transactional(readOnly = true)
    public Page<BeneficiaryResponse> list(
            long customerId,
            int page,
            int size
    ) {
        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by("id").descending()
        );

        return beneficiaryRepository
                .findByCustomer_IdAndBeneficiaryStatus(
                        customerId,
                        BeneficiaryStatus.ACTIVE,
                        pageable
                )
                .map(this::toResponse);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BeneficiaryResponse rename(
            long customerId,
            long beneficiaryId,
            String nickname
    ) {
        lockCustomer(customerId);

        Beneficiary beneficiary =
                findOwnedBeneficiary(customerId, beneficiaryId);

        if (beneficiary.getBeneficiaryStatus()
                != BeneficiaryStatus.ACTIVE) {
            throw conflict("Beneficiary is inactive");
        }

        beneficiary.rename(nickname.strip());
        beneficiaryRepository.flush();

        return toResponse(beneficiary);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deactivate(long customerId, long beneficiaryId) {
        lockCustomer(customerId);

        Beneficiary beneficiary =
                findOwnedBeneficiary(customerId, beneficiaryId);

        beneficiary.deactivate();
        beneficiaryRepository.flush();
    }

    private Customer lockCustomer(long customerId) {
        Customer customer = customerRepository
                .findByIdForUpdate(customerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Customer not found")
                );

        if (customer.getCustomerStatus() != CustomerStatus.ACTIVE) {
            throw conflict("Customer is not active");
        }

        return customer;
    }

    private Beneficiary findOwnedBeneficiary(
            long customerId,
            long beneficiaryId
    ) {
        return beneficiaryRepository
                .findByIdAndCustomerId(beneficiaryId, customerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Beneficiary not found"
                        )
                );
    }

    private BeneficiaryResponse toResponse(Beneficiary beneficiary) {
        return new BeneficiaryResponse(
                beneficiary.getId(),
                beneficiary.getBeneficiaryBankAccount().getAccountNumber(),
                beneficiary.getNickname(),
                beneficiary.getBeneficiaryStatus(),
                beneficiary.getCreatedAt(),
                beneficiary.getUpdatedAt()
        );
    }

    private ResourceAlreadyExistsException conflict(String message) {
        return new ResourceAlreadyExistsException(message);
    }
}