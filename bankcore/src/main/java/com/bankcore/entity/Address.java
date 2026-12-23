package com.bankcore.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Embeddable
public class Address {

    @Column(length = 30)
    private String houseNumber;


    @Column(length = 100)
    private String street;


    @Column(length = 60,nullable = false)
    @Size(max = 60, message = "City cannot exceed 60 characters")
    @NotBlank(message = "City is required")
    private String city;


    @Column(length = 60,nullable = false)
    @NotBlank(message = "State is required")
    @Size(max = 60, message = "State cannot exceed 60 characters")
    private String state;


    @Column(length = 100,nullable = false)
    @NotBlank(message = "Locality is required")
    @Size(max = 100, message = "Locality cannot exceed 100 characters")
    private String locality;


    @Column(length = 10,nullable = false)
    @NotBlank(message = "PostalCode is required")
    @Size(max = 10, message = "postalCode cannot exceed 10 characters")
    @Pattern(
            regexp = "^[1-9]\\d{5}$",
            message = "Enter a valid 6-digit Indian PIN code"
    )
    private String postalCode;


    @Column(length = 60,nullable = false)
    @NotBlank(message = "Country is required")
    @Size(max = 60, message = "Country cannot exceed 60 characters")
    private String country;
}
