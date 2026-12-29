package com.bankcore.controller;

import com.bankcore.dto.response.AccountResponse;
import com.bankcore.security.CustomerPrincipal;
import com.bankcore.service.BankAccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
            @PathVariable("id") long id,
            @AuthenticationPrincipal CustomerPrincipal principal
    ) {
        return ResponseEntity.ok(
                bankAccountService.freeze(
                        id,
                        principal.getCustomerId()
                )
        );
    }

    @PostMapping("/{id}/reactivate")
    public ResponseEntity<AccountResponse> reactivate(
            @PathVariable("id") long id,
            @AuthenticationPrincipal CustomerPrincipal principal
    ) {
        return ResponseEntity.ok(
                bankAccountService.reactivate(
                        id,
                        principal.getCustomerId()
                )
        );
    }
}
