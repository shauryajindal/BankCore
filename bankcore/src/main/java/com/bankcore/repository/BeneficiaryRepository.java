package com.bankcore.repository;

import com.bankcore.entity.Beneficiary;
import com.bankcore.entity.Enums.BeneficiaryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {
    List<Beneficiary> findByCustomerId(Long customerId);
    Optional<Beneficiary> findByCustomerIdAndBeneficiaryBankAccountId(Long customerId, Long beneficiaryBankAccountId);
    boolean existsByCustomerIdAndBeneficiaryBankAccountId(Long customerId, Long beneficiaryBankAccountId);
    List<Beneficiary> findByCustomerIdAndBeneficiaryStatus(Long customerId, BeneficiaryStatus beneficiaryStatus);
    Optional<Beneficiary> findByIdAndCustomerId(Long id, Long customerId);
    @EntityGraph(attributePaths = "beneficiaryBankAccount")
    Page<Beneficiary> findByCustomer_IdAndBeneficiaryStatus(Long customerId, BeneficiaryStatus beneficiaryStatus,
                                                            Pageable pageable);

    @Query("""
        select b.beneficiaryBankAccount.accountNumber
        from Beneficiary b
        where b.id = :beneficiaryId
          and b.customer.id = :customerId
        """)
    Optional<String> findAccountNumberByIdAndCustomerId(
            @Param("beneficiaryId") Long beneficiaryId,
            @Param("customerId") Long customerId
    );

}
