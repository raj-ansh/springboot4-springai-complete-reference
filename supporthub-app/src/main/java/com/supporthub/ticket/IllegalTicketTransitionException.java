package com.supporthub.ticket;

/**
 * Thrown when code tries to move a ticket into a status its current status does not allow.
 */
public class IllegalTicketTransitionException extends RuntimeException {

    public IllegalTicketTransitionException(Long ticketId, Status from, Status to) {
        super("Ticket %s cannot move from %s to %s".formatted(ticketId, from, to));
    }
}
