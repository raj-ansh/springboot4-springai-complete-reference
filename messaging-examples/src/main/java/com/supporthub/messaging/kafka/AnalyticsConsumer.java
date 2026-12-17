package com.supporthub.messaging.kafka;

import com.supporthub.messaging.TicketEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Kafka delivers "at least once": after a crash or rebalance, a record can arrive again.
 * This consumer is idempotent: it remembers processed event ids and skips repeats.
 * (In production the ids are stored in the same database transaction as the effect.)
 */
@Component
@Profile("kafka")
public class AnalyticsConsumer {

    private final Set<UUID> processed = ConcurrentHashMap.newKeySet();
    private final List<TicketEvent> counted = new CopyOnWriteArrayList<>();
    private final List<TicketEvent> deadLetters = new CopyOnWriteArrayList<>();
    private final List<String> deadLetterReasons = new CopyOnWriteArrayList<>();

    @KafkaListener(topics = KafkaConfig.TOPIC, groupId = "analytics")
    public void on(TicketEvent event) {
        if (event.ticketId() <= 0) {
            throw new IllegalArgumentException("Invalid ticket id " + event.ticketId());
        }
        if (processed.add(event.eventId())) {
            counted.add(event);
        }
    }

    @KafkaListener(topics = KafkaConfig.TOPIC + "-dlt", groupId = "analytics-dlt")
    public void onDeadLetter(TicketEvent event,
            @Header(KafkaHeaders.DLT_EXCEPTION_MESSAGE) String reason) {
        deadLetters.add(event);
        deadLetterReasons.add(reason);
    }

    public List<TicketEvent> counted() { return List.copyOf(counted); }
    public List<TicketEvent> deadLetters() { return List.copyOf(deadLetters); }
    public List<String> deadLetterReasons() { return List.copyOf(deadLetterReasons); }
}
