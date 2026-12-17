package com.supporthub.ticket;

import java.time.Instant;

/**
 * An interface-based projection: Spring Data selects only these columns
 * instead of loading full {@link Ticket} entities.
 */
public interface TicketSummary {
    Long getId();
    String getSubject();
    Status getStatus();
    Priority getPriority();
    Instant getCreatedAt();
}
