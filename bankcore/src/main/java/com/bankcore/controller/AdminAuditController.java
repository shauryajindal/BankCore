package com.bankcore.controller;

import com.bankcore.dto.response.AuditResponse;
import com.bankcore.service.AuditQueryService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/audits")
public class AdminAuditController {

    private final AuditQueryService auditQueryService;

    public AdminAuditController(AuditQueryService auditQueryService) {
        this.auditQueryService = auditQueryService;
    }

    @GetMapping
    public ResponseEntity<Page<AuditResponse>> getForEntity(
            @RequestParam("entityType") String entityType,
            @RequestParam("entityId") long entityId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(
                auditQueryService.getForEntity(
                        entityType,
                        entityId,
                        page,
                        size
                )
        );
    }
}