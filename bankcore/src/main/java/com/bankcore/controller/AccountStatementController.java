package com.bankcore.controller;

import com.bankcore.dto.response.AccountActivityResponse;
import com.bankcore.dto.response.AccountStatementResponse;
import com.bankcore.security.CustomerPrincipal;
import com.bankcore.service.AccountStatementService;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/accounts/{accountId}")
public class AccountStatementController {

    private final AccountStatementService accountStatementService;

    public AccountStatementController(
            AccountStatementService accountStatementService
    ) {
        this.accountStatementService = accountStatementService;
    }

    @GetMapping("/transactions")
    public ResponseEntity<Page<AccountActivityResponse>> getActivity(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @PathVariable("accountId") long accountId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(
                accountStatementService.getAccountActivity(
                        principal.getCustomerId(),
                        accountId,
                        page,
                        size
                )
        );
    }

    @GetMapping("/statement")
    public ResponseEntity<AccountStatementResponse> getStatement(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @PathVariable("accountId") long accountId,
            @RequestParam("from")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant from,
            @RequestParam("to")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(
                accountStatementService.getStatement(
                        principal.getCustomerId(),
                        accountId,
                        from,
                        to,
                        page,
                        size
                )
        );
    }
}