package com.bankcore.repository;

import com.bankcore.entity.Enums.VerificationStatus;
import com.bankcore.entity.KycSubmission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface KycSubmissionRepository extends JpaRepository<KycSubmission, Long> {
    List<KycSubmission> findByCustomerId(Long customerId);
    List<KycSubmission> findByVerificationStatus(VerificationStatus verificationStatus);
    List<KycSubmission> findByVerificationStatusOrderBySubmittedAtAsc(VerificationStatus verificationStatus);
    Optional<KycSubmission>findFirstByCustomerIdOrderBySubmittedAtDescIdDesc(Long customerId);
}
