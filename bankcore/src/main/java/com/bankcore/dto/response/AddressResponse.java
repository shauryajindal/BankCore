package com.bankcore.dto.response;

public record AddressResponse(
         String houseNumber,
         String street,
         String locality,
         String city,
         String state,
         String postalCode,
         String country
) {
}
