package com.bankcore.controller;

import com.bankcore.dto.request.TransferRequest;
import com.bankcore.dto.response.TransactionResponse;
import com.bankcore.security.CustomerPrincipal;
import com.bankcore.service.TransferService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> transfer(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody TransferRequest request
    ) {
        return ResponseEntity.ok(
                transferService.transfer(
                        principal.getCustomerId(),
                        idempotencyKey,
                        request
                )
        );
    }
}