package com.supporthub.ticket;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Plain unit tests: no Spring, no database, milliseconds to run.
 */
class TicketTest {

    private Ticket newTicket() {
        return new Ticket("Printer on fire", "Smoke is coming out of the printer.",
                Priority.URGENT, Category.TECHNICAL, "carla@customer.example");
    }

    @Test
    void newTicketsStartOpen() {
        assertThat(newTicket().getStatus()).isEqualTo(Status.OPEN);
    }

    @Test
    void assigningAnOpenTicketStartsWork() {
        Ticket ticket = newTicket();
        ticket.assignTo("arjun@supporthub.example");
        assertThat(ticket.getStatus()).isEqualTo(Status.IN_PROGRESS);
        assertThat(ticket.getAssignee()).isEqualTo("arjun@supporthub.example");
    }

    @Test
    void closedTicketsCannotBeReopened() {
        Ticket ticket = newTicket();
        ticket.moveTo(Status.CLOSED);
        assertThatThrownBy(() -> ticket.moveTo(Status.OPEN))
                .isInstanceOf(IllegalTicketTransitionException.class)
                .hasMessageContaining("CLOSED to OPEN");
    }

    @Test
    void commentsAreExposedReadOnly() {
        Ticket ticket = newTicket();
        ticket.addComment("arjun@supporthub.example", "Please unplug it.");
        assertThat(ticket.getComments()).hasSize(1);
        assertThatThrownBy(() -> ticket.getComments().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
