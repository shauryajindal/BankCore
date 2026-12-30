package com.bankcore.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@ConditionalOnProperty(
        name="bankcore.outbox.publisher-enabled",
        havingValue = "true"
)
public class KafkaInfrastructureConfig {
    @Bean
    public NewTopic transactionsTopic(
            @Value("${bankcore.kafka.transactions-topic}")
            String transactionsTopic
    ){
        return TopicBuilder.name(transactionsTopic)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
