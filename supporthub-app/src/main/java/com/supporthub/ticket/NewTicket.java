package com.supporthub.ticket;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * The data needed to open a ticket. Used by the web form, the REST API and the
 * email integration flow, so validation rules live in one place.
 */
public record NewTicket(
        @NotBlank(message = "Please summarise the problem")
        @Size(max = 120, message = "Keep the subject under 120 characters")
        String subject,

        @NotBlank(message = "Please describe the problem")
        @Size(min = 10, max = 4000, message = "Description must be 10 to 4000 characters")
        String description,

        @NotNull(message = "Choose a priority")
        Priority priority,

        @NotNull(message = "Choose a category")
        Category category,

        @NotBlank @Email(message = "Enter a valid email address")
        String requesterEmail) {

    /** An empty form object for the "new ticket" page. */
    public static NewTicket blank(String requesterEmail) {
        return new NewTicket("", "", Priority.MEDIUM, Category.TECHNICAL, requesterEmail);
    }
}
