package com.supporthub.ops;

import com.supporthub.ticket.PriorityCount;
import com.supporthub.ticket.TicketService;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.boot.actuate.endpoint.annotation.WriteOperation;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A custom Actuator endpoint at {@code /actuator/tickets}. Endpoints are technology
 * neutral: the same operations are available over HTTP and JMX.
 */
@Component
@Endpoint(id = "tickets")
public class TicketsEndpoint {

    private final TicketService tickets;
    private final IntakeControl intake;

    public TicketsEndpoint(TicketService tickets, IntakeControl intake) {
        this.tickets = tickets;
        this.intake = intake;
    }

    @ReadOperation
    public Map<String, Object> summary() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("active", tickets.activeCount());
        Map<String, Long> byPriority = new LinkedHashMap<>();
        for (PriorityCount pc : tickets.activeByPriority()) {
            byPriority.put(pc.priority().name(), pc.count());
        }
        result.put("activeByPriority", byPriority);
        result.put("emailIntakePaused", intake.isPaused());
        return result;
    }

    /** POST /actuator/tickets with {"paused": true|false}. */
    @WriteOperation
    public Map<String, Object> setIntake(boolean paused) {
        if (paused) {
            intake.pause();
        } else {
            intake.resume();
        }
        return Map.of("emailIntakePaused", intake.isPaused());
    }
}
