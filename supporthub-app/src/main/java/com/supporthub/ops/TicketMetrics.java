package com.supporthub.ops;

import com.supporthub.ticket.TicketOpened;
import com.supporthub.ticket.TicketRepository;
import com.supporthub.ticket.Status;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Business metrics for dashboards and alerts:
 * <ul>
 *   <li>{@code supporthub.tickets.opened} counter, tagged by priority and category</li>
 *   <li>{@code supporthub.tickets.active} gauge, sampled when metrics are scraped</li>
 * </ul>
 * Tags use small, fixed sets of values. Never tag with ids or emails: each distinct
 * tag value creates a new time series ("cardinality explosion").
 */
@Component
public class TicketMetrics {

    private final MeterRegistry registry;

    public TicketMetrics(MeterRegistry registry, TicketRepository tickets) {
        this.registry = registry;
        Gauge.builder("supporthub.tickets.active", tickets,
                        repo -> repo.countByStatusIn(Status.ACTIVE))
                .description("Tickets that are open or in progress")
                .register(registry);
    }

    @EventListener
    public void on(TicketOpened event) {
        Counter.builder("supporthub.tickets.opened")
                .description("Tickets opened, from any channel")
                .tag("priority", event.priority().name())
                .tag("category", event.category().name())
                .register(registry)
                .increment();
    }
}
