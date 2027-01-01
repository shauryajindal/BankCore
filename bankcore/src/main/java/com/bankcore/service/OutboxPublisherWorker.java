package com.bankcore.service;

import com.bankcore.entity.OutboxEvent;
import com.bankcore.repository.OutboxRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@Service
@ConditionalOnProperty(
        name="bankcore.outbox.publisher-enabled",
        havingValue="true"
)
public class OutboxPublisherWorker {
    private final OutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String topic;

    public OutboxPublisherWorker(
             OutboxRepository outboxRepository,
             KafkaTemplate<String, String> kafkaTemplate,
             @Value("${bankcore.kafka.transactions-topic}")
             String topic
) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Transactional(isolation= Isolation.READ_COMMITTED)
    public boolean publishNext(){
        var candidate=outboxRepository.lockNextReady(Instant.now());

        if(candidate.isEmpty()){
            return false;
        }

        OutboxEvent outboxEvent = candidate.get();
        outboxEvent.beginAttempt();

        try{
            kafkaTemplate.send(
                    topic,
                    outboxEvent.getPartitionKey(),
                    outboxEvent.getPayload()
            ).get(20, TimeUnit.SECONDS);

        }catch (InterruptedException e){

            Thread.currentThread().interrupt();
            recordFailure(outboxEvent,"INTERRUPTED");
            return false;
        }catch(ExecutionException | TimeoutException e){
            recordFailure(outboxEvent,e.getClass().getSimpleName());
            return true;
        }catch(RuntimeException ex){
            recordFailure(outboxEvent, ex.getClass().getSimpleName());
            return true;
        }
        outboxEvent.markPublished(Instant.now());
        log.info(
                "Outbox event acknowledged: eventId={}",
                outboxEvent.getEventId()
        );
        return true;
    }

    private void recordFailure(
            OutboxEvent event,
            String errorCode
    ) {
        event.recordFailure(errorCode, Instant.now());

        log.warn(
                "Outbox delivery failed: eventId={}, attempt={}, status={}, error={}",
                event.getEventId(),
                event.getAttempts(),
                event.getStatus(),
                errorCode
        );
    }
}
