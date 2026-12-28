package com.bankcore.repository;

import com.bankcore.entity.Beneficiary;
import com.bankcore.entity.Customer;
import com.bankcore.entity.Enums.BeneficiaryStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer,Long> {

    Optional<Customer> findByEmail(String email);
    Optional<Customer> findByPhoneNumber(String PhoneNumber);
    boolean existsByEmail(String email);
    boolean existsByPhoneNumber(String PhoneNumber);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Customer c WHERE c.id = :id")
    Optional<Customer> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = "beneficiaryBankAccount")
    Page<Beneficiary> findByCustomerIdAndBeneficiaryStatus(
            Long customerId,
            BeneficiaryStatus status,
            Pageable pageable
    );

    Optional<Beneficiary> findByIdAndCustomerId(
            Long id,
            Long customerId
    );
}
