package com.supporthub.container.notify;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Reacts to escalations without EscalationService knowing that it exists. */
@Component
public class EscalationAuditLog {

    private final List<String> entries = new CopyOnWriteArrayList<>();

    @EventListener
    void on(TicketEscalated event) {
        entries.add("ticket " + event.ticketId() + " escalated: " + event.reason());
    }

    public List<String> entries() {
        return List.copyOf(entries);
    }
}
