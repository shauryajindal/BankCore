package com.bankcore.dto.response;

import com.bankcore.entity.Enums.CustomerStatus;
import com.bankcore.entity.Enums.KycStatus;
import com.bankcore.entity.Enums.Occupation;

import java.time.Instant;
import java.time.LocalDate;

public record CustomerResponse(
        Long id,
        String firstName,
        String lastName,
        Occupation occupation,
        String email,
        String phoneNumber,
        LocalDate birthDate,
        KycStatus kycStatus,
        CustomerStatus customerStatus,
        Instant createdAt,
        AddressResponse address
) {
}
