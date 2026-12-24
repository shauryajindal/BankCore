package com.bankcore.dto.request;

import com.bankcore.entity.Enums.Occupation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record CustomerUpdateRequest(
        @NotNull
        Occupation occupation,
        @NotNull
        @Valid
        AddressRequest address
) {
}
