package com.supporthub.container.notify;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EscalationService {

    private final Notifier notifier;          // the @Primary bean: EmailNotifier
    private final Notifier pager;             // chosen by qualifier: SmsNotifier
    private final ApplicationEventPublisher events;

    public EscalationService(Notifier notifier,
                             @Qualifier("pager") Notifier pager,
                             ApplicationEventPublisher events) {
        this.notifier = notifier;
        this.pager = pager;
        this.events = events;
    }

    public List<String> escalate(long ticketId, String reason) {
        List<String> sent = List.of(
                notifier.send("team-lead@supporthub.example",
                              "Ticket " + ticketId + ": " + reason),
                pager.send("+1-555-0100", "URGENT ticket " + ticketId));
        events.publishEvent(new TicketEscalated(ticketId, reason));
        return sent;
    }
}
