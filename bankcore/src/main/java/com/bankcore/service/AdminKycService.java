package com.bankcore.service;

import com.bankcore.dto.response.KycSubmissionResponse;
import com.bankcore.entity.Customer;
import com.bankcore.entity.Enums.AccountStatus;
import com.bankcore.entity.Enums.ActorType;
import com.bankcore.entity.Enums.KycStatus;
import com.bankcore.entity.Enums.VerificationStatus;
import com.bankcore.entity.KycSubmission;
import com.bankcore.exception.ResourceAlreadyExistsException;
import com.bankcore.exception.ResourceNotFoundException;
import com.bankcore.repository.BankAccountRepository;
import com.bankcore.repository.CustomerRepository;
import com.bankcore.repository.KycSubmissionRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class AdminKycService {

    private final CustomerRepository customerRepository;
    private final KycSubmissionRepository kycSubmissionRepository;
    private final BankAccountRepository bankAccountRepository;
    private final AuditLogService auditLogService;

    public AdminKycService(
            CustomerRepository customerRepository,
            KycSubmissionRepository kycSubmissionRepository,
            BankAccountRepository bankAccountRepository,
            AuditLogService auditService
    ) {
        this.customerRepository = customerRepository;
        this.kycSubmissionRepository = kycSubmissionRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.auditLogService = auditService;
    }
    @Transactional
    public Page<KycSubmissionResponse> getPending(int page,int size){
        PageRequest pageable=PageRequest.of(
                Math.max(page,0),
                Math.min(Math.max(size,1),100),
                Sort.by("submittedAt","id").ascending()
        );
        return kycSubmissionRepository
                .findByVerificationStatus(
                        VerificationStatus.PENDING,
                        pageable
                ).map(this::toResponse);
    }

    @Transactional
    public KycSubmissionResponse approve(long submissionId,long adminId){
        return review(submissionId,adminId,true,null);
    }

    @Transactional
    public KycSubmissionResponse reject(long submissionId,long adminId,String reason){
        return review(submissionId,adminId,false,reason);
    }

    private KycSubmissionResponse review(long submissionId,long adminId,boolean isApproved,String reason){
        Long customerId=kycSubmissionRepository
                .findCustomerIdBySubmissionId(submissionId)
                .orElseThrow(()->new ResourceNotFoundException("Kyc submission not found"));
        if(customerId.longValue()==adminId){
            throw new ResourceAlreadyExistsException("You cannot review you own Kyc submission");
        }
        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(()->new ResourceNotFoundException("Customer not found"));

        KycSubmission submission=kycSubmissionRepository
                .findByIdForUpdate(submissionId)
                .orElseThrow(()->new ResourceNotFoundException("Kyc submission not found"));

        if(submission.getVerificationStatus()!=
        VerificationStatus.PENDING || customer.getKycStatus()!= KycStatus.PENDING){
            throw new ResourceAlreadyExistsException("Only pending kyc submission requests can be viewed");
        }

        Instant now=Instant.now();
        submission.setReviewedByCustomerId(adminId);
        submission.setReviewedAt(now);

        if (isApproved) {
            submission.setVerificationStatus(VerificationStatus.VERIFIED);
            submission.setVerifiedAt(now);
            submission.setRejectionReason(null);

            customer.setKycStatus(KycStatus.VERIFIED);

            bankAccountRepository.findByCustomerIdAndStatusForUpdate(
                    customerId,
                    AccountStatus.PENDING_KYC
            ).forEach(account ->
                    account.setAccountStatus(AccountStatus.ACTIVE)
            );
        } else {
            submission.setVerificationStatus(VerificationStatus.REJECTED);
            submission.setVerifiedAt(null);
            submission.setRejectionReason(reason.strip());

            customer.setKycStatus(KycStatus.REJECTED);
        }

        auditLogService.record(
                adminId,
                ActorType.ADMIN,
                isApproved ? "KYC_APPROVED" : "KYC_REJECTED",
                "KYC_SUBMISSION",
                submission.getId(),
                isApproved
                        ? "KYC approved; eligible pending accounts activated"
                        : "KYC rejected"
        );

        kycSubmissionRepository.flush();

        return toResponse(submission);
    }
    private KycSubmissionResponse toResponse(KycSubmission submission){
        return new KycSubmissionResponse(
                submission.getId(),
                submission.getDocumentType(),
                submission.getVerificationStatus(),
                submission.getSubmittedAt(),
                submission.getVerifiedAt(),
                submission.getRejectionReason()
        );
    }


}
