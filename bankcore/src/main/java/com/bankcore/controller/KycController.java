package com.bankcore.controller;

import com.bankcore.dto.request.KycSubmissionRequest;
import com.bankcore.dto.response.KycSubmissionResponse;
import com.bankcore.security.CustomerPrincipal;
import com.bankcore.service.KycService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/customers/me/kyc")
public class KycController {
    private final KycService kycService;
    public KycController(KycService kycService) {
        this.kycService = kycService;
    }

    @PostMapping
    public ResponseEntity<KycSubmissionResponse> submit(
            @AuthenticationPrincipal CustomerPrincipal principal,
           @Valid @RequestBody KycSubmissionRequest request
            ){
        KycSubmissionResponse res=kycService.submit(
                principal.getCustomerId(),
                request
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @GetMapping
    public ResponseEntity<KycSubmissionResponse> getLatest(
            @AuthenticationPrincipal CustomerPrincipal principal
    ){
        KycSubmissionResponse res=kycService.getLatest(principal.getCustomerId());
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }
}
