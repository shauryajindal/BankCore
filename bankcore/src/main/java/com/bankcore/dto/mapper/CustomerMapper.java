package com.bankcore.dto.mapper;

import com.bankcore.dto.request.AddressRequest;
import com.bankcore.dto.request.CustomerRegistrationRequest;
import com.bankcore.dto.response.AddressResponse;
import com.bankcore.dto.response.CustomerResponse;
import com.bankcore.entity.Address;
import com.bankcore.entity.Customer;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ObjectFactory;
import org.mapstruct.ReportingPolicy;


@Mapper(componentModel = "spring",unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CustomerMapper {

    Address toAddress(AddressRequest request);
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "firstName", ignore = true)
    @Mapping(target = "lastName", ignore = true)
    @Mapping(target = "email", ignore = true)
    @Mapping(target = "phoneNumber", ignore = true)
    @Mapping(target = "passwordHash", ignore = true)
    @Mapping(target = "birthDate", ignore = true)
    @Mapping(target = "occupation", ignore = true)
    @Mapping(target = "address", ignore = true)
    @Mapping(target = "role", ignore = true)
    @Mapping(target = "kycStatus", ignore = true)
    @Mapping(target = "customerStatus", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Customer toCustomer(
            CustomerRegistrationRequest request,
            String email,
            String phoneNumber,
            String passwordHash
    );
    @ObjectFactory
    default Customer createCustomer(
            CustomerRegistrationRequest request,
            String email,
            String phoneNumber,
            String passwordHash
    ){
        return Customer.createForRegistration(
                request.firstName(),
                request.lastName(),
                email,
                phoneNumber,
                passwordHash,
                request.birthDate(),
                request.occupation(),
                toAddress(request.address())
        );
    }


    CustomerResponse toCustomerResponse(Customer customer);

    AddressResponse toAddressResponse(Address address);

}
