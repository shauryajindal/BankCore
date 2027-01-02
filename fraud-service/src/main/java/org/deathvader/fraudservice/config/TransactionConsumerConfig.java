package org.deathvader.fraudservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
@ConditionalOnProperty(
        name = "bankcore.kafka.consumer-enabled",
        havingValue = "true"
)
public class TransactionConsumerConfig {

    @Bean
    public NewTopic transactionsDeadLetterTopic(
            @Value("${bankcore.kafka.transactions-topic}")
            String topic
    ) {
        return TopicBuilder.name(topic + ".fraud.DLT")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public DefaultErrorHandler transactionEventErrorHandler(
            KafkaTemplate<String, String> kafkaTemplate,
            @Value("${bankcore.kafka.transactions-topic}")
            String topic
    ) {
        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        kafkaTemplate,
                        (record, exception) -> new TopicPartition(
                                topic + ".fraud.DLT",
                                record.partition()
                        )
                );

        recoverer.setFailIfSendResultIsError(true);

        return new DefaultErrorHandler(
                recoverer,
                new FixedBackOff(1000L, 2L)
        );
    }
}
