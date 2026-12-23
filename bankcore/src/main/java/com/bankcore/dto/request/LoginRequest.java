package com.bankcore.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(

        @Email(message="Please enter a valid email")
        @NotBlank(message="Email is required")
        String email,
        @NotBlank(message="password is required")
        String password
) {
    @Override
    public String toString() {
        return "LoginRequest[Credentials=REDACTED]";
    }
}
