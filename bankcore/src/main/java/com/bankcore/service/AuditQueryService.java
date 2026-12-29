package com.bankcore.service;

import com.bankcore.dto.response.AuditResponse;
import com.bankcore.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AuditQueryService {

    private final AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public Page<AuditResponse> getForEntity(
            String entityType,
            long entityId,
            int page,
            int size
    ) {
        if (entityType.isBlank()
                || entityType.length() > 50
                || entityId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid entity type or ID"
            );
        }

        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );

        return auditLogRepository.findByEntityTypeAndEntityId(
                entityType,
                entityId,
                pageable
        ).map(log -> new AuditResponse(
                log.getId(),
                log.getActorId(),
                log.getActorType(),
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getDescription(),
                log.getCreatedAt()
        ));
    }
}