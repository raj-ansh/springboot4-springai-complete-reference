package com.supporthub.messaging;

import com.supporthub.ticket.TicketOpened;
import org.springframework.jms.core.JmsClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;

/**
 * Forwards {@link TicketOpened} domain events to the {@code supporthub.tickets.opened}
 * JMS queue so other systems (billing, analytics, notifications) can react.
 * <p>
 * {@code AFTER_COMMIT} means a message is only sent once the ticket is really saved.
 * If the send fails after commit, the event is lost; Chapter 13 discusses the
 * transactional outbox pattern that closes this gap.
 */
@Component
public class TicketEventPublisher {

    public static final String OPENED_QUEUE = "supporthub.tickets.opened";

    private final JmsClient jms;

    public TicketEventPublisher(JmsClient jms) {
        this.jms = jms;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(TicketOpened event) {
        jms.destination(OPENED_QUEUE)
           .send(event, Map.of("priority", event.priority().name()));
    }
}
