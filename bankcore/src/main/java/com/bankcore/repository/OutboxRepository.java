package com.bankcore.repository;

import com.bankcore.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface OutboxRepository
        extends JpaRepository<OutboxEvent, Long> {

    @Query(
            value = """
                SELECT *
                FROM outbox_event
                WHERE status = 'PENDING'
                  AND next_attempt_at <= :now
                ORDER BY id
                LIMIT 1
                FOR UPDATE SKIP LOCKED
                """,
            nativeQuery = true
    )
    Optional<OutboxEvent> lockNextReady(@Param("now") Instant now);
}