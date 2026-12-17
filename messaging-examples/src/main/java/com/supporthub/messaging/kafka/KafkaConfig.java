package com.supporthub.messaging.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
@Profile("kafka")
public class KafkaConfig {

    public static final String TOPIC = "ticket-events";

    /** Three partitions allow up to three consumers in a group to share the work. */
    @Bean
    NewTopic ticketEventsTopic() {
        return TopicBuilder.name(TOPIC).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic ticketEventsDeadLetterTopic() {
        return TopicBuilder.name(TOPIC + "-dlt").partitions(3).replicas(1).build();
    }

    /**
     * Retry a failing record twice, then publish it to "ticket-events-dlt" (same partition)
     * so one bad record does not block the partition. Spring Boot applies this
     * error handler bean to the auto-configured listener container factory.
     */
    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> template) {
        var recoverer = new DeadLetterPublishingRecoverer(template,
                (record, ex) -> new TopicPartition(TOPIC + "-dlt", record.partition()));
        var handler = new DefaultErrorHandler(recoverer, new FixedBackOff(100L, 2));
        handler.addNotRetryableExceptions(IllegalArgumentException.class);
        return handler;
    }
}
