package com.bankcore.controller;

import com.bankcore.dto.response.AccountResponse;
import com.bankcore.service.BankAccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/accounts")
public class AdminBankAccountController {

    private final BankAccountService bankAccountService;

    public AdminBankAccountController(
            BankAccountService bankAccountService
    ) {
        this.bankAccountService = bankAccountService;
    }

    @PostMapping("/{id}/freeze")
    public ResponseEntity<AccountResponse> freeze(
            @PathVariable("id") long id
    ) {
        return ResponseEntity.ok(
                bankAccountService.freeze(id)
        );
    }

    @PostMapping("/{id}/reactivate")
    public ResponseEntity<AccountResponse> reactivate(
            @PathVariable("id") long id
    ) {
        return ResponseEntity.ok(
                bankAccountService.reactivate(id)
        );
    }
}
