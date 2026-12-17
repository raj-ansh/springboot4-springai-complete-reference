package com.supporthub.api;

import com.supporthub.ticket.Status;
import jakarta.validation.constraints.NotNull;

/** Request body for {@code PATCH /api/tickets/{id}/status}. */
public record StatusChange(@NotNull Status status) {
}
