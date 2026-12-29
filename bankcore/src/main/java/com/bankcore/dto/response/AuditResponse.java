package com.bankcore.dto.response;

import com.bankcore.entity.Enums.ActorType;

import java.time.Instant;

public record AuditResponse(
        Long id,
        Long actorId,
        ActorType actorType,
        String action,
        String entityType,
        Long entityId,
        String description,
        Instant createdAt
) {
}