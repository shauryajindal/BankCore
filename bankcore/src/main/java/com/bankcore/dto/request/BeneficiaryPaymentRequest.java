package com.bankcore.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record BeneficiaryPaymentRequest(

        @NotNull
        @Positive
        Long sourceAccountId,

        @NotNull
        @Positive
        Long beneficiaryId,

        @NotNull
        @DecimalMin("0.01")
        @Digits(integer = 17, fraction = 2)
        BigDecimal amount,

        @Size(max = 150)
        String description

) {
}