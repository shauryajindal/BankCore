package com.bankcore.service;

import com.bankcore.entity.AuditLog;
import com.bankcore.entity.Enums.ActorType;
import com.bankcore.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(
            Long actorId,
            ActorType actorType,
            String action,
            String entityType,
            Long entityId,
            String description
    ) {
        auditLogRepository.save(
                AuditLog.create(
                        actorId,
                        actorType,
                        action,
                        entityType,
                        entityId,
                        description
                )
        );
    }
}