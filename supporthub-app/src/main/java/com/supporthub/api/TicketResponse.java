package com.supporthub.api;

import com.supporthub.ticket.Category;
import com.supporthub.ticket.Priority;
import com.supporthub.ticket.Status;
import com.supporthub.ticket.Ticket;

import java.time.Instant;
import java.util.List;

/**
 * The JSON shape of a ticket. A separate record keeps the API contract stable even
 * when the JPA entity changes, and prevents accidental exposure of internal fields.
 */
public record TicketResponse(long id, String subject, String description, Priority priority,
                             Category category, Status status, String requesterEmail,
                             String assignee, Instant createdAt, Instant updatedAt,
                             List<CommentResponse> comments) {

    public record CommentResponse(String author, String body, Instant createdAt) {
    }

    public static TicketResponse from(Ticket t) {
        return new TicketResponse(t.getId(), t.getSubject(), t.getDescription(),
                t.getPriority(), t.getCategory(), t.getStatus(), t.getRequesterEmail(),
                t.getAssignee(), t.getCreatedAt(), t.getUpdatedAt(),
                t.getComments().stream()
                        .map(c -> new CommentResponse(c.getAuthor(), c.getBody(),
                                c.getCreatedAt()))
                        .toList());
    }
}
