package com.supporthub.container.autoconfig;

/** Formats internal ticket ids for humans, e.g. 42 -> "SH-000042". */
@FunctionalInterface
public interface TicketNumberFormatter {

    String format(long ticketId);
}
