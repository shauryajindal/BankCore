package com.bankcore.dto.request;

import jakarta.validation.constraints.*;

public record BeneficiaryRequest(

        @NotBlank
        @Pattern(regexp = "\\d{20}")
        String accountNumber,

        @NotBlank
        @Size(max = 50)
        String nickname

) {
}