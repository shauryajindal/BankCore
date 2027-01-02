package org.deathvader.fraudservice;

import lombok.RequiredArgsConstructor;
import org.deathvader.fraudservice.entity.TransactionEventInbox;
import org.deathvader.fraudservice.event.BankEvent;
import org.deathvader.fraudservice.event.TransactionCompletedData;
import org.deathvader.fraudservice.repository.TransactionEventInboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransactionEventProcessor {

    private final TransactionEventInboxRepository repository;
    private final JsonMapper jsonMapper;

    @Transactional
    public boolean process(
            String payload,
            String topic,
            int partition,
            long offset
    ) {
        if (payload == null || payload.length() > 65536) {
            throw invalid("Missing or oversized event payload");
        }

        BankEvent event = jsonMapper.readValue(
                payload,
                BankEvent.class
        );

        validate(event);

        var existing = repository.findById(event.eventId());

        if (existing.isPresent()) {
            if (!existing.get().getPayload().equals(payload)) {
                throw invalid(
                        "Event ID was reused with different content"
                );
            }

            return false;
        }

        repository.saveAndFlush(
                TransactionEventInbox.create(
                        event.eventId(),
                        event.data().transactionId(),
                        topic,
                        partition,
                        offset,
                        payload
                )
        );

        return true;
    }

    private void validate(BankEvent event) {
        if (event == null || event.eventId() == null) {
            throw invalid("Missing event ID");
        }

        UUID parsedId = UUID.fromString(event.eventId());

        if (!parsedId.toString().equals(event.eventId())) {
            throw invalid("Event ID must be a canonical UUID");
        }

        if (event.schemaVersion() != 1
                || !"TRANSACTION_COMPLETED".equals(event.eventType())
                || !"bankcore".equals(event.producer())
                || !"TRANSACTION".equals(event.aggregateType())
                || event.occurredAt() == null) {
            throw invalid("Unsupported event contract");
        }

        TransactionCompletedData data = event.data();

        if (data == null
                || data.transactionId() == null
                || data.transactionId() <= 0
                || data.customerId() == null
                || data.customerId() <= 0
                || data.initiatedByCustomerId() == null
                || data.initiatedByCustomerId() <= 0
                || data.transactionReference() == null
                || data.transactionReference().isBlank()
                || !Objects.equals(
                event.aggregateId(),
                data.transactionId().toString()
        )
                || !Objects.equals(
                event.correlationId(),
                data.transactionReference()
        )
                || !"INR".equals(data.currency())) {
            throw invalid("Invalid transaction event data");
        }

        if (data.amount() == null
                || !data.amount().matches(
                "[0-9]{1,17}(\\.[0-9]{1,2})?"
        )
                || new BigDecimal(data.amount()).signum() <= 0) {
            throw invalid("Invalid event amount");
        }

        boolean sourcePresent =
                positive(data.sourceAccountId())
                        && positive(data.sourceCustomerId());

        boolean destinationPresent =
                positive(data.destinationAccountId())
                        && positive(data.destinationCustomerId());

        boolean validShape = switch (
                Objects.requireNonNullElse(
                        data.transactionType(), ""
                )
                ) {
            case "DEPOSIT" ->
                    data.sourceAccountId() == null
                            && data.sourceCustomerId() == null
                            && destinationPresent;

            case "WITHDRAWAL" ->
                    sourcePresent
                            && data.destinationAccountId() == null
                            && data.destinationCustomerId() == null;

            case "TRANSFER" ->
                    sourcePresent
                            && destinationPresent
                            && !data.sourceAccountId()
                            .equals(data.destinationAccountId());

            default -> false;
        };

        if (!validShape) {
            throw invalid("Invalid transaction account structure");
        }
    }

    private boolean positive(Long value) {
        return value != null && value > 0;
    }

    private IllegalArgumentException invalid(String message) {
        return new IllegalArgumentException(message);
    }
}