package com.supporthub.messaging;

import com.supporthub.messaging.kafka.AnalyticsConsumer;
import com.supporthub.messaging.kafka.KafkaTicketPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@ActiveProfiles("kafka")
@Testcontainers
class KafkaMessagingTest {

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.1.0");

    @Autowired KafkaTicketPublisher publisher;
    @Autowired AnalyticsConsumer analytics;

    @Test
    void duplicatesAreIgnoredAndPoisonRecordsGoToTheDeadLetterTopic() throws Exception {
        TicketEvent first = TicketEvent.opened(10, "HIGH");
        TicketEvent duplicate = new TicketEvent(first.eventId(), 10, "OPENED", "HIGH");
        TicketEvent other = TicketEvent.opened(11, "LOW");
        TicketEvent poison = new TicketEvent(UUID.randomUUID(), -5, "OPENED", "LOW");

        publisher.publish(first).get();
        publisher.publish(duplicate).get();
        publisher.publish(other).get();
        publisher.publish(poison).get();

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
            assertThat(analytics.counted()).containsExactlyInAnyOrder(first, other);
            assertThat(analytics.deadLetters()).containsExactly(poison);
        });
        // The dead-letter record says why it failed, for whoever investigates it.
        assertThat(analytics.deadLetterReasons()).singleElement().asString()
                .endsWith("threw exception; Invalid ticket id -5");
    }
}
