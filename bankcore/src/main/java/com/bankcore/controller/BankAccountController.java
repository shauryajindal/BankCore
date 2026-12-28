package com.bankcore.controller;

import com.bankcore.dto.request.AccountOpeningRequest;
import com.bankcore.dto.response.AccountResponse;
import com.bankcore.entity.BankAccount;
import com.bankcore.security.CustomerPrincipal;
import com.bankcore.service.AuthenticationService;
import com.bankcore.service.BankAccountService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/accounts")
public class BankAccountController {

    private final BankAccountService bankAccountService;
    @Autowired
    public BankAccountController(BankAccountService bankAccountService){
        this.bankAccountService = bankAccountService;
    }
    @PostMapping
    public ResponseEntity<AccountResponse> open(
            @AuthenticationPrincipal CustomerPrincipal customerPrincipal,
            @Valid @RequestBody AccountOpeningRequest request
            ){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        bankAccountService.open(
                                customerPrincipal.getCustomerId(),
                                request
                        )
                );
    }

    @GetMapping
    public ResponseEntity<Page<AccountResponse>> getMyAccounts(
            @AuthenticationPrincipal CustomerPrincipal customerPrincipal,
            @RequestParam(defaultValue = "0")int page,
            @RequestParam(defaultValue = "20")int size
    ){
        return ResponseEntity.ok(bankAccountService.getMyAccounts(
                customerPrincipal.getCustomerId(),
                page,
                size
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getMyAccount(
            @AuthenticationPrincipal CustomerPrincipal customerPrincipal,
            @PathVariable("id") long id
    ){
        return ResponseEntity.ok(bankAccountService.getMyAccount(
                customerPrincipal.getCustomerId(),
                id
        ));
    }

    @PostMapping("/{id}/close")
    public ResponseEntity<AccountResponse> closeMyAccount(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @PathVariable("id") long id
    ) {
        return ResponseEntity.ok(
                bankAccountService.closeMyAccount(
                        principal.getCustomerId(),
                        id
                )
        );
    }

}
