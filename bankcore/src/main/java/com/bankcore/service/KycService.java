package com.bankcore.service;

import com.bankcore.dto.request.KycSubmissionRequest;
import com.bankcore.dto.response.KycSubmissionResponse;
import com.bankcore.entity.Customer;
import com.bankcore.entity.Enums.CustomerStatus;
import com.bankcore.entity.Enums.KycStatus;
import com.bankcore.entity.KycSubmission;
import com.bankcore.exception.ResourceAlreadyExistsException;
import com.bankcore.exception.ResourceNotFoundException;
import com.bankcore.repository.CustomerRepository;
import com.bankcore.repository.KycSubmissionRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class KycService {

    private final CustomerRepository customerRepository;
    private final KycSubmissionRepository kycSubmissionRepository;
    public KycService(CustomerRepository customerRepository, KycSubmissionRepository kycSubmissionRepository) {
        this.customerRepository = customerRepository;
        this.kycSubmissionRepository = kycSubmissionRepository;
    }

    @Transactional
    public KycSubmissionResponse submit(
            Long customerId,
            KycSubmissionRequest request) {

        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(()-> new ResourceNotFoundException("Customer not found"));

        if(customer.getCustomerStatus()!= CustomerStatus.ACTIVE){
            throw new ResourceAlreadyExistsException("Customer not active");
        }

        if(customer.getKycStatus()==KycStatus.PENDING){
            throw new ResourceAlreadyExistsException("A Kyc is already pending");
        }
        if(customer.getKycStatus()==KycStatus.VERIFIED){
            throw new ResourceAlreadyExistsException("A Kyc is already verified");
        }

        KycSubmission submission = KycSubmission.create(
                customer,
                request.documentType(),
                request.documentNumber()
        );
        customer.setKycStatus(KycStatus.PENDING);
        KycSubmission saved=kycSubmissionRepository.save(submission);
        return toResponse(saved);
    }

    @Transactional
    public KycSubmissionResponse getLatest(Long customerId){
        KycSubmission submission=kycSubmissionRepository
                .findFirstByCustomerIdOrderBySubmittedAtDescIdDesc(customerId)
                .orElseThrow(()-> new ResourceNotFoundException("No kyc Submission found"));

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
