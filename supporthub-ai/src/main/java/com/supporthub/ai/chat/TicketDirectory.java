package com.supporthub.ai.chat;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Stand-in for the SupportHub ticket API. In a real deployment this class would call
 * supporthub-app's REST API with the HTTP service client shown in Chapter 11.
 */
@Component
public class TicketDirectory {

    public record TicketView(long id, String ownerEmail, String subject, String status) {
    }

    private final Map<Long, TicketView> tickets = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong(1000);

    public TicketDirectory() {
        tickets.put(42L, new TicketView(42, "carla@customer.example",
                "Invoice missing", "IN_PROGRESS"));
        tickets.put(43L, new TicketView(43, "dana@customer.example",
                "SSO setup", "OPEN"));
    }

    public Optional<TicketView> find(long id) {
        return Optional.ofNullable(tickets.get(id));
    }

    public TicketView open(String ownerEmail, String subject) {
        long id = ids.incrementAndGet();
        TicketView view = new TicketView(id, ownerEmail, subject, "OPEN");
        tickets.put(id, view);
        return view;
    }
}
