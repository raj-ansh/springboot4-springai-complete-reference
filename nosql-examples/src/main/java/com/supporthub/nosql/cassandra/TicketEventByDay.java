package com.supporthub.nosql.cassandra;

import org.springframework.data.cassandra.core.cql.Ordering;
import org.springframework.data.cassandra.core.cql.PrimaryKeyType;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyClass;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyColumn;
import org.springframework.data.cassandra.core.mapping.PrimaryKey;
import org.springframework.data.cassandra.core.mapping.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Designed for ONE query: "show the events for category X on day D, newest first".
 * In Cassandra you model tables around queries. The partition key (category, day)
 * decides which node stores the row and keeps each partition bounded in size;
 * the clustering column (occurredAt DESC) decides the order inside the partition.
 */
@Table("ticket_events_by_day")
public record TicketEventByDay(
        @PrimaryKey Key key,
        long ticketId,
        String type,
        String summary) {

    @PrimaryKeyClass
    public record Key(
            @PrimaryKeyColumn(name = "category", ordinal = 0, type = PrimaryKeyType.PARTITIONED)
            String category,
            @PrimaryKeyColumn(name = "day", ordinal = 1, type = PrimaryKeyType.PARTITIONED)
            LocalDate day,
            @PrimaryKeyColumn(name = "occurred_at", ordinal = 2,
                    type = PrimaryKeyType.CLUSTERED, ordering = Ordering.DESCENDING)
            Instant occurredAt,
            @PrimaryKeyColumn(name = "event_id", ordinal = 3, type = PrimaryKeyType.CLUSTERED)
            UUID eventId) {
    }
}
