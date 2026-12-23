package com.bankcore.controller;

import com.bankcore.dto.request.CustomerRegistrationRequest;
import com.bankcore.dto.response.CustomerResponse;
import com.bankcore.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private CustomerService customerService;
    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping()
    public ResponseEntity<CustomerResponse> registerCustomer(
            @Valid @RequestBody CustomerRegistrationRequest customerRegistrationRequest
    ) {

        CustomerResponse customerResponse=customerService.registerCustomer(customerRegistrationRequest);

        return ResponseEntity.
                status(HttpStatus.CREATED).body(customerResponse);
    }
}
