package com.bankcore.controller;

import com.bankcore.dto.request.BeneficiaryPaymentRequest;
import com.bankcore.dto.response.TransactionResponse;
import com.bankcore.security.CustomerPrincipal;
import com.bankcore.service.TransferService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final TransferService transferService;

    public PaymentController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> pay(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody BeneficiaryPaymentRequest request
    ) {
        return ResponseEntity.ok(
                transferService.payBeneficiary(
                        principal.getCustomerId(),
                        idempotencyKey,
                        request
                )
        );
    }
}