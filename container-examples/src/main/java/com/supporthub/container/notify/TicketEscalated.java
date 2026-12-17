package com.supporthub.container.notify;

/** An application event: published by one bean, observed by any number of listeners. */
public record TicketEscalated(long ticketId, String reason) { }
