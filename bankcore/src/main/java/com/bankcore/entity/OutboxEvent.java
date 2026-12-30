package com.bankcore.entity;

import com.bankcore.entity.Enums.OutboxStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
        name="outbox_event",
        uniqueConstraints = {
                @UniqueConstraint(
                        name="uk_outbox_event_id",
                        columnNames = "event_id"
                )
        },
        indexes={
                @Index(
                        name="idx_outbox_pending",
                        columnList="status,next_attempt_at,id"
                )
        }
)
public class OutboxEvent {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(name="event_id",
             nullable=false,
              updatable = false,
             length=36)
    private String eventId;
    @Column(
            name = "event_type",
            nullable = false,
            updatable = false,
            length = 60
    )
    private String eventType;
    @Column(
            name = "aggregate_type",
            nullable = false,
            updatable = false,
            length = 40
    )
    private String aggregateType;
    @Column(
            name = "aggregate_id",
            nullable = false,
            updatable = false,
            length = 50
    )
    private String aggregateId;
    @Column(
            name = "partition_key",
            nullable = false,
            updatable = false,
            length = 50
    )
    private String partitionKey;
    @Column(
            nullable = false,
            updatable = false,
            columnDefinition = "LONGTEXT"
    )
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OutboxStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;

    private Instant publishedAt;

    @Column(length = 1000)
    private String lastError;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    private Long version;

    public static String newEventId() {
        return UUID.randomUUID().toString();
    }

    public static OutboxEvent pending(
            String eventId,
            String eventType,
            String aggregateType,
            String aggregateId,
            String partitionKey,
            String payload
    ) {
        Instant now = Instant.now();

        OutboxEvent event = new OutboxEvent();

        event.eventId = eventId;
        event.eventType = eventType;
        event.aggregateType = aggregateType;
        event.aggregateId = aggregateId;
        event.partitionKey = partitionKey;
        event.payload = payload;
        event.status = OutboxStatus.PENDING;
        event.attempts = 0;
        event.nextAttemptAt = now;
        event.createdAt = now;

        return event;
    }

    public void beginAttempt(){
        if(status!=OutboxStatus.PENDING){
            throw new IllegalStateException("Only pending status can be published");
        }
        attempts++;
    }

    public void markPublished(Instant now){
        status=OutboxStatus.PUBLISHED;
        publishedAt = now;
        lastError=null;
    }
    public void recordFailure(String errorCode,Instant now){
        lastError=errorCode;

        if(attempts>=10){
            status=OutboxStatus.FAILED;
            return;
        }

        // Exponential BackOff

        long delaySeconds=1L<<Math.min(attempts,8);

        nextAttemptAt = now.plusSeconds(delaySeconds);
    }
}
