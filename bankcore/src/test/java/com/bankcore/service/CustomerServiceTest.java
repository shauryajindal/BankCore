package com.bankcore.service;

import com.bankcore.dto.mapper.CustomerMapper;
import com.bankcore.dto.request.AddressRequest;
import com.bankcore.dto.request.CustomerRegistrationRequest;
import com.bankcore.dto.response.CustomerResponse;
import com.bankcore.entity.Customer;
import com.bankcore.entity.Enums.CustomerStatus;
import com.bankcore.entity.Enums.KycStatus;
import com.bankcore.entity.Enums.Occupation;
import com.bankcore.exception.ResourceAlreadyExistsException;
import com.bankcore.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private CustomerMapper customerMapper;
    @InjectMocks
    private CustomerService customerService;


    private CustomerRegistrationRequest createRegistrationRequest() {

        AddressRequest address = new AddressRequest(
                "1",
                "16th cross",
                "Bangalore",
                "Karnataka",
                "neeladri",
                "560100",
                "India"
        );

        return new CustomerRegistrationRequest(
                "Shaurya",
                "Jindal",
                "shauryajindal21@gmail.com",
                "+916395008505",
                Occupation.STUDENT,
                "qwertyuiop",
                address,
                LocalDate.of(2007, 2, 28)
        );
    }
    @Test
    void shouldRegisterNewCustomer() {
        when(customerRepository.existsByEmail("shauryajindal21@gmail.com"))
                .thenReturn(false);
        when(customerRepository.existsByPhoneNumber("+916395008505"))
                .thenReturn(false);
        when(passwordEncoder.encode("qwertyuiop"))
                .thenReturn("encoded_password_hash");

        Customer customer = mock(Customer.class);
        CustomerRegistrationRequest req = createRegistrationRequest();

        when(customerMapper.toCustomer(
                req,
                "shauryajindal21@gmail.com",
                "+916395008505",
                "encoded_password_hash"
        )).thenReturn(customer);

        when(customerRepository.save(customer)).thenReturn(customer);

        CustomerResponse expectedResponse = new CustomerResponse(
                1L,
                "Shaurya",
                "Jindal",
                Occupation.STUDENT,
                "shauryajindal21@gmail.com",
                "+916395008505",
                LocalDate.of(2007, 2, 28),
                KycStatus.NOT_SUBMITTED,
                CustomerStatus.ACTIVE,
                Instant.now(),
                null
        );

        when(customerMapper.toCustomerResponse(customer))
                .thenReturn(expectedResponse);

        CustomerResponse actualResponse = customerService.registerCustomer(req);

        assertNotNull(actualResponse);
        assertEquals(expectedResponse, actualResponse);

        verify(customerRepository).existsByEmail("shauryajindal21@gmail.com");

        verify(customerRepository).existsByPhoneNumber("+916395008505");

        verify(passwordEncoder).encode("qwertyuiop");

        verify(customerMapper).toCustomer(
                req,
                "shauryajindal21@gmail.com",
                "+916395008505",
                "encoded_password_hash"
        );

        verify(customerRepository).save(customer);

        verify(customerMapper).toCustomerResponse(customer);

    }

    @Test
    void shouldThrowExceptionWhenEmailAlreadyExists(){
        when(customerRepository.existsByEmail("shauryajindal21@gmail.com")).thenReturn(true);

        CustomerRegistrationRequest req = createRegistrationRequest();
        assertThrows(ResourceAlreadyExistsException.class,
                ()->customerService.registerCustomer(req));

        verify(customerRepository, never())
                .existsByPhoneNumber(anyString());

        verify(passwordEncoder, never())
                .encode(anyString());

        verify(customerMapper, never())
                .toCustomer(any(), anyString(), anyString(), anyString());

        verify(customerRepository, never())
                .save(any());
    }

    @Test
    void shouldThrowExceptionWhenPhoneNumberAlreadyExists(){
        when(customerRepository.existsByPhoneNumber("+916395008505")).thenReturn(true);
        when(customerRepository.existsByEmail("shauryajindal21@gmail.com")).thenReturn(false);

        CustomerRegistrationRequest req = createRegistrationRequest();
        assertThrows(ResourceAlreadyExistsException.class,
                ()->customerService.registerCustomer(req));

        verify(passwordEncoder, never())
                .encode(anyString());

        verify(customerRepository)
                .existsByEmail("shauryajindal21@gmail.com");

        verify(customerMapper, never())
                .toCustomer(any(), anyString(), anyString(), anyString());

        verify(customerRepository, never())
                .save(any());
    }

    @Test
    void shouldNormalizeEmailBeforeCheckingExistence(){
        CustomerRegistrationRequest req = new CustomerRegistrationRequest(
                "Shaurya",
                "Jindal",
                "  ShauryaJindal21@GMAIL.COM  ",
                "+916395008505",
                Occupation.STUDENT,
                "qwertyuiop",
                null,
                LocalDate.of(2007, 2, 28)
        );
        when(customerRepository.existsByEmail("shauryajindal21@gmail.com")).thenReturn(true);

        assertThrows(ResourceAlreadyExistsException.class,
                ()->customerService.registerCustomer(req));

        verify(customerRepository).existsByEmail("shauryajindal21@gmail.com");
        verify(customerRepository, never())
                .existsByPhoneNumber(anyString());

        verify(passwordEncoder, never())
                .encode(anyString());

        verify(customerRepository, never())
                .save(any());

    }

    @Test
    void shouldNormalizePhoneNumberBeforeCheckingExistence(){
        CustomerRegistrationRequest req = new CustomerRegistrationRequest(
                "Shaurya",
                "Jindal",
                "shauryajindal21@gmail.com",
                " +916395008505  ",
                Occupation.STUDENT,
                "qwertyuiop",
                null,
                LocalDate.of(2007, 2, 28)
        );
        when(customerRepository.existsByEmail("shauryajindal21@gmail.com")).thenReturn(false);
        when(customerRepository.existsByPhoneNumber("+916395008505")).thenReturn(true);


        assertThrows(ResourceAlreadyExistsException.class,
                ()->customerService.registerCustomer(req));

        verify(customerRepository).existsByPhoneNumber("+916395008505");

        verify(passwordEncoder, never())
                .encode(anyString());

        verify(customerRepository, never())
                .save(any());

    }

    @Test
    void shouldNotSaveCustomerWhenPasswordEncodingFails() {

        CustomerRegistrationRequest req = createRegistrationRequest();

        when(customerRepository.existsByEmail(req.email())).thenReturn(false);
        when(customerRepository.existsByPhoneNumber(req.phoneNumber())).thenReturn(false);

        when(passwordEncoder.encode(req.password()))
                .thenThrow(new RuntimeException("Password encoding failed"));

        assertThrows(RuntimeException.class,
                () -> customerService.registerCustomer(req));

        verify(passwordEncoder).encode(req.password());

        verify(customerMapper, never())
                .toCustomer(any(), anyString(), anyString(), anyString());

        verify(customerRepository, never()).save(any());
    }

    @Test
    void shouldPropagateExceptionWhenCustomerSaveFails() {

        CustomerRegistrationRequest req = createRegistrationRequest();
        Customer customer = mock(Customer.class);

        when(customerRepository.existsByEmail(req.email())).thenReturn(false);
        when(customerRepository.existsByPhoneNumber(req.phoneNumber())).thenReturn(false);
        when(passwordEncoder.encode(req.password())).thenReturn("encoded_hash");

        when(customerMapper.toCustomer(
                req, req.email(), req.phoneNumber(), "encoded_hash"
        )).thenReturn(customer);

        when(customerRepository.save(customer))
                .thenThrow(new RuntimeException("Database unavailable"));

        assertThrows(RuntimeException.class,
                () -> customerService.registerCustomer(req));

        verify(customerRepository).save(customer);

        verify(customerMapper, never()).toCustomerResponse(any());
    }

    @Test
    void shouldPropagateExceptionWhenCustomerMappingFails() {

        CustomerRegistrationRequest req = createRegistrationRequest();

        when(customerRepository.existsByEmail(req.email())).thenReturn(false);
        when(customerRepository.existsByPhoneNumber(req.phoneNumber())).thenReturn(false);
        when(passwordEncoder.encode(req.password())).thenReturn("encoded_hash");

        when(customerMapper.toCustomer(
                req, req.email(), req.phoneNumber(), "encoded_hash"
        )).thenThrow(new RuntimeException("Mapping failed"));

        assertThrows(RuntimeException.class,
                () -> customerService.registerCustomer(req));

        verify(customerMapper).toCustomer(
                req, req.email(), req.phoneNumber(), "encoded_hash"
        );

        verify(customerRepository, never()).save(any());
    }

}
