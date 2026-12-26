package com.bankcore.controller;

import com.bankcore.dto.request.KycRejectionRequest;
import com.bankcore.dto.request.KycSubmissionRequest;
import com.bankcore.dto.response.KycSubmissionResponse;
import com.bankcore.security.CustomerPrincipal;
import com.bankcore.service.AdminKycService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/kyc")
public class AdminKycController {

    private final AdminKycService adminKycService;
    public  AdminKycController(AdminKycService adminKycService) {
        this.adminKycService = adminKycService;
    }

    @GetMapping("/pending")
    public ResponseEntity<Page<KycSubmissionResponse>> getPending(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ){
        return ResponseEntity.status(HttpStatus.OK).body(adminKycService.getPending(page, size));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<KycSubmissionResponse> approve(
            @PathVariable("id") long id,
            @AuthenticationPrincipal CustomerPrincipal principal
    ){
        return ResponseEntity.status(HttpStatus.OK).body(
                adminKycService.approve(
                        id,
                        principal.getCustomerId()
                )
        );
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<KycSubmissionResponse> reject(
            @PathVariable("id") long id,
            @AuthenticationPrincipal CustomerPrincipal principal,
            @Valid  @RequestBody KycRejectionRequest request
    ){
        return ResponseEntity.status(HttpStatus.OK).body(
                adminKycService.reject(
                        id,
                        principal.getCustomerId(),
                        request.reason()
                )
        );
    }




}
