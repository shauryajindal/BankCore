package org.deathvader.fraudservice.event;
import java.time.Instant;

public record BankEvent(
        String eventId,
        String eventType,
        int schemaVersion,
        Instant occurredAt,
        String producer,
        String aggregateType,
        String aggregateId,
        String correlationId,
        TransactionCompletedData data
) {
}

