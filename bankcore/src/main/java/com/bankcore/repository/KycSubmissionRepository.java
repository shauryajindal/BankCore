package com.bankcore.repository;

import com.bankcore.entity.Enums.VerificationStatus;
import com.bankcore.entity.KycSubmission;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface KycSubmissionRepository extends JpaRepository<KycSubmission, Long> {
    List<KycSubmission> findByCustomerId(Long customerId);
    List<KycSubmission> findByVerificationStatus(VerificationStatus verificationStatus);
    List<KycSubmission> findByVerificationStatusOrderBySubmittedAtAsc(VerificationStatus verificationStatus);
    Optional<KycSubmission>findFirstByCustomerIdOrderBySubmittedAtDescIdDesc(Long customerId);

    Page<KycSubmission>findByVerificationStatus(VerificationStatus verificationStatus, Pageable pageable);

    @Query("""
           select s.customerId
           from KycSubmission s
           where s.id==:id
""")
    Optional<Long> findCustomerIdBySubmissionId(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from KycSubmission s where s.id==:id")
    Optional<KycSubmission> findByIdForUpdate(@Param("id")Long id);
}
