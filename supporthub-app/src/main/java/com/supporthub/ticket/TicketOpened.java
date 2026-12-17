package com.supporthub.ticket;

import java.time.Instant;

/**
 * Domain event published after a ticket is created. Other parts of the application
 * (metrics, messaging, notifications) react to it without the service knowing about them.
 */
public record TicketOpened(long ticketId, String subject, Priority priority,
                           Category category, String requesterEmail, Instant openedAt) {

    public static TicketOpened from(Ticket ticket) {
        return new TicketOpened(ticket.getId(), ticket.getSubject(), ticket.getPriority(),
                ticket.getCategory(), ticket.getRequesterEmail(), Instant.now());
    }
}
