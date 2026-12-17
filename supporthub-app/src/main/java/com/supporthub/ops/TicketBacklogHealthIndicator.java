package com.supporthub.ops;

import com.supporthub.config.SupportHubProperties;
import com.supporthub.ticket.TicketRepository;
import com.supporthub.ticket.Status;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Reports a custom "BACKLOG" status when too many tickets are waiting.
 * The bean name "ticketBacklog" becomes the component name in /actuator/health.
 * <p>
 * This indicator is deliberately NOT part of the liveness or readiness groups:
 * a large backlog is a business problem, and restarting pods would not fix it.
 */
@Component("ticketBacklog")
public class TicketBacklogHealthIndicator implements HealthIndicator {

    private final TicketRepository tickets;
    private final SupportHubProperties properties;

    public TicketBacklogHealthIndicator(TicketRepository tickets,
                                        SupportHubProperties properties) {
        this.tickets = tickets;
        this.properties = properties;
    }

    @Override
    public Health health() {
        long active = tickets.countByStatusIn(Status.ACTIVE);
        int threshold = properties.backlogWarningThreshold();
        Health.Builder builder = active > threshold ? Health.status("BACKLOG") : Health.up();
        return builder.withDetail("activeTickets", active)
                      .withDetail("threshold", threshold)
                      .build();
    }
}
