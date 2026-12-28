package com.bankcore.controller;

import com.bankcore.dto.request.BeneficiaryRequest;
import com.bankcore.dto.request.BeneficiaryRenameRequest;
import com.bankcore.dto.response.BeneficiaryResponse;
import com.bankcore.security.CustomerPrincipal;
import com.bankcore.service.BeneficiaryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/beneficiaries")
public class BeneficiaryController {

    private final BeneficiaryService beneficiaryService;

    public BeneficiaryController(BeneficiaryService beneficiaryService) {
        this.beneficiaryService = beneficiaryService;
    }

    @PostMapping
    public ResponseEntity<BeneficiaryResponse> add(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @Valid @RequestBody BeneficiaryRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                beneficiaryService.add(
                        principal.getCustomerId(),
                        request
                )
        );
    }

    @GetMapping
    public ResponseEntity<Page<BeneficiaryResponse>> list(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(
                beneficiaryService.list(
                        principal.getCustomerId(), page, size
                )
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<BeneficiaryResponse> rename(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @PathVariable("id") long id,
            @Valid @RequestBody BeneficiaryRenameRequest request
    ) {
        return ResponseEntity.ok(
                beneficiaryService.rename(
                        principal.getCustomerId(),
                        id,
                        request.nickname()
                )
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @PathVariable("id") long id
    ) {
        beneficiaryService.deactivate(
                principal.getCustomerId(), id
        );

        return ResponseEntity.noContent().build();
    }
}