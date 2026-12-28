package com.bankcore.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record DepositRequest(
        @NotNull
        @Positive
        long accountId,

        @NotNull
        @DecimalMin("0.01")
        @Digits(integer=17,fraction=2)
        BigDecimal amount,

        @Size(max=150)
        String description
) {
}
