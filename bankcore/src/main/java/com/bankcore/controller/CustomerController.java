package com.bankcore.controller;

import com.bankcore.dto.request.CustomerRegistrationRequest;
import com.bankcore.dto.request.CustomerUpdateRequest;
import com.bankcore.dto.response.CustomerResponse;
import com.bankcore.security.CustomerPrincipal;
import com.bankcore.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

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

    @GetMapping("/me")
    public ResponseEntity<CustomerResponse> getCurrentCustomer(
            @AuthenticationPrincipal CustomerPrincipal principal) {
        CustomerResponse res=customerService.getCurrentCustomer(principal.getCustomerId());
        return ResponseEntity.
                status(HttpStatus.OK).body(res);
    }

    @PutMapping("/me")
    public ResponseEntity<CustomerResponse> updateCustomer(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @Valid @RequestBody CustomerUpdateRequest customerUpdateRequest
    ){
        CustomerResponse res=customerService.updateCustomer(principal.getCustomerId(), customerUpdateRequest);
        return ResponseEntity.
                status(HttpStatus.OK).body(res);
    }
}


