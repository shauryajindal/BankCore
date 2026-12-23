package com.bankcore.repository;

import com.bankcore.entity.Beneficiary;
import com.bankcore.entity.Enums.BeneficiaryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {
    List<Beneficiary> findByCustomerId(Long customerId);
    Optional<Beneficiary> findByCustomerIdAndBeneficiaryBankAccountId(Long customerId, Long beneficiaryBankAccountId);
    boolean existsByCustomerIdAndBeneficiaryBankAccountId(Long customerId, Long beneficiaryBankAccountId);
    List<Beneficiary> findByCustomerIdAndBeneficiaryStatus(Long customerId, BeneficiaryStatus beneficiaryStatus);
}
