package com.bankcore.controller;

import com.bankcore.dto.request.WithdrawalRequest;
import com.bankcore.dto.response.TransactionResponse;
import com.bankcore.security.CustomerPrincipal;
import com.bankcore.service.WithdrawalService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/withdrawals")
public class WithdrawalController {

    private final WithdrawalService withdrawalService;

    public WithdrawalController(WithdrawalService withdrawalService) {
        this.withdrawalService = withdrawalService;
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> withdraw(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody WithdrawalRequest request
    ) {
        return ResponseEntity.ok(
                withdrawalService.withdraw(
                        principal.getCustomerId(),
                        idempotencyKey,
                        request
                )
        );
    }
}