package org.deathvader.fraudservice.messaging;



import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.deathvader.fraudservice.TransactionEventProcessor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        name = "bankcore.kafka.consumer-enabled",
        havingValue = "true"
)
public class TransactionEventListener {

    private final TransactionEventProcessor processor;

    @KafkaListener(
            topics = "${bankcore.kafka.transactions-topic}",
            groupId = "${bankcore.kafka.transaction-consumer-group}"
    )
    public void consume(ConsumerRecord<String, String> record) {
        boolean inserted = processor.process(
                record.value(),
                record.topic(),
                record.partition(),
                record.offset()
        );

        log.info(
                "Transaction event handled: partition={}, offset={}, new={}",
                record.partition(),
                record.offset(),
                inserted
        );
    }
}
