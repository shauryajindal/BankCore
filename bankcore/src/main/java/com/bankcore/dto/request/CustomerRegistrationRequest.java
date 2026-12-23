package com.bankcore.dto.request;

import com.bankcore.entity.Enums.Occupation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record CustomerRegistrationRequest(
        @NotBlank
        @Size(max=50)
        String firstName,
        @NotBlank
        @Size(max=50)
        String lastName,
        @Email(message = "Please enter a valid email")
        @NotBlank
        @Size(max=255)
        String email,
        @NotBlank
        @Size(max=15)
        @Pattern(
                regexp="^\\+[1-9]\\d{6,14}$",
                message="Phone number must be in valid E.164 format (e.g., +919876543210)"
        )
        String phoneNumber,
        @NotNull
        Occupation occupation,
        @NotBlank
        @Size(min = 8, max = 72,
                message = "Password must be between 8 and 72 characters")
        String password,
        @NotNull
        @Valid
        AddressRequest address,
        @NotNull
        @Past(message="DOB must be in past")
        LocalDate birthDate
) {

}
