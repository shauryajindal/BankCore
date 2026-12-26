package com.bankcore.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record KycRejectionRequest(

        @NotBlank
        @Size(min = 1, max = 100)
        String reason
) {
}
