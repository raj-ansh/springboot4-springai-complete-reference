package com.supporthub.nosql.cassandra;

import org.springframework.data.cassandra.repository.CassandraRepository;

import java.time.LocalDate;
import java.util.List;

public interface TicketEventRepository
        extends CassandraRepository<TicketEventByDay, TicketEventByDay.Key> {

    /** Uses only the partition key, so Cassandra reads exactly one partition. */
    List<TicketEventByDay> findByKeyCategoryAndKeyDay(String category, LocalDate day);
}
