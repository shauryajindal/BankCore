package com.bankcore.dto.response;

import com.bankcore.entity.Enums.DocumentType;
import com.bankcore.entity.Enums.VerificationStatus;

import java.time.Instant;

public record KycSubmissionResponse(
        Long id,
        DocumentType documentType,
        VerificationStatus verificationStatus,
        Instant submittedAt,
        Instant verifiedAt,
        String rejectionReason
) {
}
