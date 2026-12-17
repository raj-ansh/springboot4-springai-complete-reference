package com.supporthub.container.lifecycle;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Shows the life-cycle callbacks: after injection, and before the context closes. */
@Component
public class CannedReplyCatalog {

    private static final Logger log = LoggerFactory.getLogger(CannedReplyCatalog.class);

    private final Map<String, String> replies = new ConcurrentHashMap<>();
    private volatile boolean closed;

    @PostConstruct
    void load() {
        // Runs once, after the constructor and dependency injection have finished.
        replies.put("password", "You can reset your password from the sign-in page.");
        replies.put("invoice", "Invoices are under Billing > Documents.");
        log.info("Loaded {} canned replies", replies.size());
    }

    @PreDestroy
    void close() {
        // Runs when the application context shuts down: release resources here.
        closed = true;
        log.info("Canned reply catalog closed");
    }

    public String reply(String topic) {
        return replies.getOrDefault(topic, "An agent will get back to you shortly.");
    }

    public boolean isClosed() {
        return closed;
    }
}
