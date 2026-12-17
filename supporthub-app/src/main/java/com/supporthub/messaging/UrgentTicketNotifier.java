package com.supporthub.messaging;

import com.supporthub.ticket.TicketOpened;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Consumes ticket events. A message selector means this listener only
 * receives URGENT tickets; the broker filters the rest.
 */
@Component
public class UrgentTicketNotifier {

    private static final Logger log = LoggerFactory.getLogger(UrgentTicketNotifier.class);

    private final List<Long> paged = new CopyOnWriteArrayList<>();

    @JmsListener(destination = TicketEventPublisher.OPENED_QUEUE,
                 selector = "priority = 'URGENT'")
    public void onUrgentTicket(TicketOpened event) {
        log.info("Paging on-call agent for urgent ticket #{}: {}",
                event.ticketId(), event.subject());
        paged.add(event.ticketId());
    }

    /** Visible for tests and the admin dashboard. */
    public List<Long> pagedTicketIds() {
        return List.copyOf(paged);
    }
}
