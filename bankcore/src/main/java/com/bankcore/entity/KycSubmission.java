package com.bankcore.entity;

import com.bankcore.entity.Enums.DocumentType;
import com.bankcore.entity.Enums.VerificationStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor(access= AccessLevel.PROTECTED)
@Entity
public class KycSubmission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Customer is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="customer_id",nullable=false)
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(nullable=false,length=30)
    @NotNull(message = "Document type is required")
    private DocumentType documentType;

    @Column(nullable=false,length=100)
    @NotBlank(message = "Document number is required")
    @Size(max = 100)
    private String documentNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable=false,length=20)
    @NotNull
    private VerificationStatus verificationStatus=VerificationStatus.PENDING;

    @Column(name="reviewed_by_customer_id")
    private Long reviewedByCustomerId;

    private Instant reviewedAt;

    @Column(nullable=false)
    private Instant submittedAt;

    @Column(nullable=true)
    private Instant verifiedAt;

    @Size(max = 255)
    @Column(length = 255)
    private String rejectionReason;

    @PrePersist
    protected void onCreate() {
        submittedAt = Instant.now();
    }

    public static KycSubmission create(
            Customer customer,
            DocumentType documentType,
            String documentNumber
    ){

        KycSubmission kycSubmission = new KycSubmission();
        kycSubmission.customer = customer;
        kycSubmission.documentType = documentType;
        kycSubmission.documentNumber = documentNumber;
        kycSubmission.verificationStatus = VerificationStatus.PENDING;
        return kycSubmission;
    }
}
