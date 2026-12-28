package com.bankcore.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BeneficiaryRenameRequest(
        @NotBlank
        @Size(max = 50)
        String nickname
) {
}