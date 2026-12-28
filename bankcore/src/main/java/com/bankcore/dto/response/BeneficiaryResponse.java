package com.bankcore.dto.response;

import com.bankcore.entity.Enums.BeneficiaryStatus;

import java.time.Instant;

public record BeneficiaryResponse(
        Long id,
        String accountNumber,
        String nickname,
        BeneficiaryStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}