package com.supporthub.messaging.kafka;

import com.supporthub.messaging.TicketEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
@Profile("kafka")
public class KafkaTicketPublisher {

    private final KafkaTemplate<Long, TicketEvent> kafka;

    public KafkaTicketPublisher(KafkaTemplate<Long, TicketEvent> kafka) {
        this.kafka = kafka;
    }

    /**
     * The ticket id is the record key. Records with the same key go to the same
     * partition, so all events for one ticket are consumed in the order sent.
     */
    public CompletableFuture<SendResult<Long, TicketEvent>> publish(TicketEvent event) {
        return kafka.send(KafkaConfig.TOPIC, event.ticketId(), event);
    }
}
