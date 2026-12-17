package com.supporthub.ticket;

/**
 * Thrown when a ticket id does not exist, or exists but is not visible to the caller.
 * Treating "not yours" the same as "not found" avoids leaking which ids exist.
 */
public class TicketNotFoundException extends RuntimeException {

    private final long ticketId;

    public TicketNotFoundException(long ticketId) {
        super("Ticket %d was not found".formatted(ticketId));
        this.ticketId = ticketId;
    }

    public long getTicketId() {
        return ticketId;
    }
}
