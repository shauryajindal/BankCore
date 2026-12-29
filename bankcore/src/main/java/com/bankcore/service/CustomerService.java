package com.bankcore.service;

import com.bankcore.dto.mapper.CustomerMapper;
import com.bankcore.dto.request.CustomerRegistrationRequest;
import com.bankcore.dto.request.CustomerUpdateRequest;
import com.bankcore.dto.response.CustomerResponse;
import com.bankcore.entity.Customer;
import com.bankcore.entity.Enums.ActorType;
import com.bankcore.exception.ResourceAlreadyExistsException;
import com.bankcore.exception.ResourceNotFoundException;
import com.bankcore.repository.CustomerRepository;
import jakarta.transaction.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;
@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final CustomerMapper customerMapper;
    private final AuditLogService auditLogService;
    public CustomerService(CustomerRepository customerRepository, PasswordEncoder passwordEncoder,
                           CustomerMapper customerMapper,AuditLogService auditLogService) {
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.customerMapper = customerMapper;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public CustomerResponse registerCustomer(CustomerRegistrationRequest customerRegistrationRequest){
        String email=customerRegistrationRequest.email()
                .trim().toLowerCase(Locale.ROOT);
        String phoneNumber=customerRegistrationRequest.phoneNumber().trim();

        if (customerRepository.existsByEmail(email)) {
            throw new ResourceAlreadyExistsException("Email is already registered");
        }

        if (customerRepository.existsByPhoneNumber(phoneNumber)) {
            throw new ResourceAlreadyExistsException("Phone number is already registered");
        }

        String passwordHash=passwordEncoder.encode(customerRegistrationRequest.password());

        Customer customer=customerMapper.toCustomer(
                customerRegistrationRequest,
                email,
                phoneNumber,
                passwordHash
        );
        Customer savedCustomer=customerRepository.save(customer);
        return customerMapper.toCustomerResponse(savedCustomer);


    }

    @Transactional
    public CustomerResponse updateCustomer(long customerId,CustomerUpdateRequest customerUpdateRequest){
        Customer customer = customerRepository
                .findByIdForUpdate(customerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Customer not found")
                );
        customer.setOccupation(customerUpdateRequest.occupation());
        customer.setAddress(
                customerMapper.toAddress(customerUpdateRequest.address())
        );

        auditLogService.record(
                customerId,
                ActorType.valueOf(customer.getRole().name()),
                "CUSTOMER_PROFILE_UPDATED",
                "CUSTOMER",
                customer.getId(),
                "Customer profile updated"
        );

        customerRepository.save(customer);
        return customerMapper.toCustomerResponse(customer);
    }

    @Transactional
    public CustomerResponse getCurrentCustomer(long customerId){
        return customerMapper.toCustomerResponse(findCustomer(customerId));
    }
    private Customer findCustomer(long customerId){
        return customerRepository.findById(customerId)
                .orElseThrow(()-> new  ResourceNotFoundException("Customer not found"));
    }


}
