package com.bankcore.dto.request;

import com.bankcore.entity.Enums.AccountType;
import jakarta.validation.constraints.NotNull;

public record AccountOpeningRequest(
        @NotNull
        AccountType accountType
) {
}
