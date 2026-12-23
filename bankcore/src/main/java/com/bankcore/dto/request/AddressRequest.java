package com.bankcore.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressRequest(

        @Size(max=30,min=1)
        String houseNumber,
        @Size(max=100,min=1)
        String street,
        @NotBlank(message="city is required")
        @Size(max = 60, message = "City cannot exceed 60 characters")
        String city,
        @NotBlank(message = "State is required")
        @Size(max = 60, message = "State cannot exceed 60 characters")
        String state,
        @NotBlank(message = "locality is required")
        @Size(max = 100, message = "Locality cannot exceed 100 characters")
        String locality,
        @NotBlank(message = "postalCode is required")
        @Size(max = 10, message = "postalCode cannot exceed 10 characters")
        @Pattern(
                regexp = "^[1-9]\\d{5}$",
                message = "Enter a valid 6-digit Indian PIN code"
        )
        String postalCode,
        @NotBlank(message = "Country is required")
        @Size(max = 60, message = "Country cannot exceed 60 characters")
        String country
) {
}
