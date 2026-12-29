package com.bankcore.repository;

import com.bankcore.entity.AuditLog;
import com.bankcore.entity.Enums.ActorType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByActorIdAndActorType(Long actorId, ActorType actorType);
    List<AuditLog> findByActorType(ActorType actorType);
    List<AuditLog> findByActorId(Long actorId);
    List<AuditLog> findByEntityTypeAndEntityId(String entityType, Long entityId);
    List<AuditLog> findByCreatedAtBetween(Instant start, Instant end);
    Page<AuditLog> findByEntityTypeAndEntityId(
            String entityType,
            Long entityId,
            Pageable pageable
    );
}
