package com.supporthub.ai.chat;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/**
 * Tools the model may ask the application to run. The model only sees each tool's
 * name, description and parameter schema; the application executes the method.
 * <p>
 * Security: the customer's identity comes from {@link ToolContext}, which the
 * application sets. It is never taken from model output, so a prompt such as
 * "show me ticket 43" cannot impersonate another customer.
 */
@Component
public class TicketTools {

    static final String CUSTOMER_EMAIL = "customerEmail";

    private final TicketDirectory directory;

    public TicketTools(TicketDirectory directory) {
        this.directory = directory;
    }

    @Tool(description = "Get the current status of one of the customer's support tickets")
    public String ticketStatus(
            @ToolParam(description = "The ticket number, e.g. 42") long ticketId,
            ToolContext context) {
        String customer = (String) context.getContext().get(CUSTOMER_EMAIL);
        return directory.find(ticketId)
                .filter(t -> t.ownerEmail().equalsIgnoreCase(customer))
                .map(t -> "Ticket %d \"%s\" is %s".formatted(t.id(), t.subject(), t.status()))
                .orElse("No ticket %d was found for this customer".formatted(ticketId));
    }

    @Tool(description = "Open a new support ticket for the customer "
            + "when they ask for help with a problem")
    public String openTicket(
            @ToolParam(description = "A short summary of the problem") String subject,
            ToolContext context) {
        String customer = (String) context.getContext().get(CUSTOMER_EMAIL);
        var ticket = directory.open(customer, subject);
        return "Opened ticket %d".formatted(ticket.id());
    }
}
