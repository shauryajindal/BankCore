package org.deathvader.fraudservice.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

@Entity
@Getter
@Immutable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "transaction_event_inbox")
public class TransactionEventInbox {

    @Id
    @Column(length = 36, updatable = false)
    private String eventId;

    @Column(nullable = false, updatable = false)
    private Long transactionId;

    @Column(nullable = false, updatable = false, length = 100)
    private String sourceTopic;

    @Column(nullable = false, updatable = false)
    private int partitionNumber;

    @Column(nullable = false, updatable = false)
    private long recordOffset;

    @Column(
            nullable = false,
            updatable = false,
            columnDefinition = "LONGTEXT"
    )
    private String payload;

    @Column(nullable = false, updatable = false)
    private Instant receivedAt;

    public static TransactionEventInbox create(
            String eventId,
            Long transactionId,
            String sourceTopic,
            int partitionNumber,
            long recordOffset,
            String payload
    ) {
        TransactionEventInbox entry = new TransactionEventInbox();

        entry.eventId = eventId;
        entry.transactionId = transactionId;
        entry.sourceTopic = sourceTopic;
        entry.partitionNumber = partitionNumber;
        entry.recordOffset = recordOffset;
        entry.payload = payload;
        entry.receivedAt = Instant.now();

        return entry;
    }
}
