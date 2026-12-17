package com.supporthub.nosql.cassandra;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.cassandra.test.autoconfigure.DataCassandraTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.cassandra.CassandraContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataCassandraTest
@Testcontainers
class TicketEventRepositoryTest {

    @Container
    @ServiceConnection
    static CassandraContainer cassandra = new CassandraContainer("cassandra:5.0")
            .withInitScript("cassandra-init.cql");

    @Autowired
    TicketEventRepository events;

    @Test
    void partitionIsReadNewestFirst() {
        LocalDate today = LocalDate.of(2026, 12, 13);
        Instant base = Instant.parse("2026-12-13T09:00:00Z");
        events.save(event("BILLING", today, base, 1, "OPENED"));
        events.save(event("BILLING", today, base.plus(2, ChronoUnit.HOURS), 1, "RESOLVED"));
        events.save(event("BILLING", today, base.plus(1, ChronoUnit.HOURS), 2, "OPENED"));
        events.save(event("TECHNICAL", today, base, 3, "OPENED"));

        var billingToday = events.findByKeyCategoryAndKeyDay("BILLING", today);

        assertThat(billingToday).extracting(TicketEventByDay::type)
                .containsExactly("RESOLVED", "OPENED", "OPENED");
    }

    private static TicketEventByDay event(String category, LocalDate day, Instant at,
                                          long ticketId, String type) {
        var key = new TicketEventByDay.Key(category, day, at, UUID.randomUUID());
        return new TicketEventByDay(key, ticketId, type, type + " ticket " + ticketId);
    }
}
