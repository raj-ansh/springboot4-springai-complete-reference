package com.supporthub.reactive;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

/**
 * A ticket as seen by the live dashboard. R2DBC maps flat rows only: there are no
 * JPA-style relationships, so the agent is referenced by id ({@code agentId}).
 */
@Table
public record LiveTicket(@Id Long id, String subject, String priority, String status,
                         Long agentId, Instant createdAt) {

    public static LiveTicket open(String subject, String priority) {
        return new LiveTicket(null, subject, priority, "OPEN", null, Instant.now());
    }

    public LiveTicket withStatus(String newStatus) {
        return new LiveTicket(id, subject, priority, newStatus, agentId, createdAt);
    }

    public LiveTicket assignedTo(long agent) {
        return new LiveTicket(id, subject, priority, "IN_PROGRESS", agent, createdAt);
    }
}
