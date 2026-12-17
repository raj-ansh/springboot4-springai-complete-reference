package com.supporthub.ticket;

import com.supporthub.config.PersistenceConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The same repository, against the database production uses. Flyway runs the real
 * migrations on PostgreSQL, and Hibernate validates the schema it finds there.
 */
@DataJpaTest(properties = "spring.flyway.locations=classpath:db/migration")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Import(PersistenceConfig.class)
class PostgresTicketRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired TicketRepository tickets;
    @Autowired JdbcClient jdbc;

    @Test
    void migrationsRunOnPostgres() {
        assertThat(jdbc.sql("select version()").query(String.class).single())
                .startsWith("PostgreSQL 18");
        assertThat(jdbc.sql("select max(version) from flyway_schema_history")
                .query(String.class).single()).isEqualTo("1");
    }

    @Test
    void queueOrderIsTheSameOnPostgres() {
        for (Priority priority : Priority.values()) {
            tickets.save(new Ticket(priority.name().toLowerCase(), "Description long enough",
                    priority, Category.TECHNICAL, "a@example.com"));
        }

        assertThat(tickets.findQueue(Status.ACTIVE, PageRequest.of(0, 10))
                .map(Ticket::getSubject).getContent())
                .containsExactly("urgent", "high", "medium", "low");
    }
}
