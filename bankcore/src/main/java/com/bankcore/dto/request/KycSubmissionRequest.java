package com.bankcore.dto.request;

import com.bankcore.entity.Enums.DocumentType;
import com.bankcore.entity.KycSubmission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record KycSubmissionRequest(
        @NotBlank
        @Size(min = 1, max = 100)
        String documentNumber,
        @NotNull
        DocumentType documentType){
}
