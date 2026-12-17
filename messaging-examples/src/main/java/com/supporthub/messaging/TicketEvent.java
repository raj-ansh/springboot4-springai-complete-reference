package com.supporthub.messaging;

import java.util.UUID;

/**
 * An event that crosses process boundaries. It carries an {@code eventId} so that
 * consumers can recognise a redelivered message and process it only once.
 */
public record TicketEvent(UUID eventId, long ticketId, String type, String priority) {

    public static TicketEvent opened(long ticketId, String priority) {
        return new TicketEvent(UUID.randomUUID(), ticketId, "OPENED", priority);
    }
}
