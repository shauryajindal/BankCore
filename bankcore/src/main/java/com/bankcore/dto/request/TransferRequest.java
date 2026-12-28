package com.bankcore.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record TransferRequest(
        @NotNull
        @Positive
        Long sourceAccountId,

        @NotBlank
        @Pattern(regexp="\\d{20}")
        String destinationAccountNumber,

        @NotNull
        @DecimalMin("0.01")
        @Digits(integer=17,fraction=2)
        BigDecimal amount,

        @Size(max=150)
        String description
) {
}
