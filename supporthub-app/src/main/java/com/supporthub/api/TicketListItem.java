package com.supporthub.api;

import com.supporthub.ticket.Category;
import com.supporthub.ticket.Priority;
import com.supporthub.ticket.Status;
import com.supporthub.ticket.Ticket;

import java.time.Instant;

/**
 * One row of a ticket list. It deliberately has no comments: a list should not load
 * every ticket's conversation, and the queue query does not fetch them (Chapter 6).
 */
public record TicketListItem(long id, String subject, Priority priority, Category category,
                             Status status, String assignee, Instant createdAt) {

    public static TicketListItem from(Ticket t) {
        return new TicketListItem(t.getId(), t.getSubject(), t.getPriority(), t.getCategory(),
                t.getStatus(), t.getAssignee(), t.getCreatedAt());
    }
}
