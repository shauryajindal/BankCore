package com.bankcore.controller;

import com.bankcore.dto.request.DepositRequest;
import com.bankcore.dto.response.TransactionResponse;
import com.bankcore.security.CustomerPrincipal;
import com.bankcore.service.DepositService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/deposits")
public class AdminDepositController {

    private final DepositService depositService;
    public AdminDepositController(DepositService depositService){
        this.depositService = depositService;
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> deposit(
            @AuthenticationPrincipal CustomerPrincipal customerPrincipal,
            @Valid @RequestBody DepositRequest depositRequest,
            @RequestHeader("Idempotency-Key") String idempotencyKey
            ){
        return ResponseEntity.ok(
                depositService.deposit(
                        customerPrincipal.getCustomerId(),
                        depositRequest,
                        idempotencyKey
                )
        );
    }

}
