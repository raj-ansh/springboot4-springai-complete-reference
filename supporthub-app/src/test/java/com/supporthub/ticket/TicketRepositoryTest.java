package com.supporthub.ticket;

import com.supporthub.config.PersistenceConfig;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A JPA "slice" test: only JPA, Flyway and the repositories are started, against an
 * in-memory database, and each test runs in a transaction that is rolled back.
 * The demo-data location is excluded so tests control their own data.
 */
@DataJpaTest(properties = {
        "spring.flyway.locations=classpath:db/migration",
        "spring.jpa.properties.hibernate.generate_statistics=true" // lets tests count SQL
})
@Import(PersistenceConfig.class)
class TicketRepositoryTest {

    @Autowired
    TicketRepository tickets;

    @Autowired
    EntityManager entityManager;

    private Ticket save(String subject, Priority priority, String email) {
        return tickets.save(new Ticket(subject, "Description long enough", priority,
                Category.TECHNICAL, email));
    }

    @Test
    void queueOrdersByBusinessPriorityNotAlphabetically() {
        save("low", Priority.LOW, "a@example.com");
        save("urgent", Priority.URGENT, "a@example.com");
        save("medium", Priority.MEDIUM, "a@example.com");
        save("high", Priority.HIGH, "a@example.com");

        List<String> subjects = tickets.findQueue(Status.ACTIVE, PageRequest.of(0, 10))
                .map(Ticket::getSubject).getContent();

        assertThat(subjects).containsExactly("urgent", "high", "medium", "low");
    }

    @Test
    void auditingFillsTimestampsAndCreator() {
        Ticket saved = save("audited", Priority.LOW, "a@example.com");
        entityManager.flush();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
        assertThat(saved.getCreatedBy()).isEqualTo("system");
    }

    @Test
    void projectionReturnsOnlyTheRequestersTickets() {
        save("mine", Priority.LOW, "me@example.com");
        save("theirs", Priority.LOW, "them@example.com");

        var page = tickets.findByRequesterEmailOrderByCreatedAtDesc("me@example.com",
                                                                    PageRequest.of(0, 10));

        assertThat(page.getContent())
                .extracting(TicketSummary::getSubject)
                .containsExactly("mine");
    }

    @Test
    void entityGraphLoadsCommentsWithTheTicket() {
        Ticket ticket = save("with comments", Priority.LOW, "a@example.com");
        ticket.addComment("agent", "First reply");
        ticket.addComment("agent", "Second reply");
        entityManager.flush();
        entityManager.clear();

        Ticket loaded = tickets.findWithCommentsById(ticket.getId()).orElseThrow();
        entityManager.detach(loaded); // comments must already be loaded, not lazily fetched later

        assertThat(loaded.getComments()).extracting(Comment::getBody)
                .containsExactly("First reply", "Second reply");
    }

    @Test
    void sortingAStringEnumColumnIsAlphabetical() {
        save("low", Priority.LOW, "a@example.com");
        save("urgent", Priority.URGENT, "a@example.com");
        save("medium", Priority.MEDIUM, "a@example.com");
        save("high", Priority.HIGH, "a@example.com");

        // The naive approach: ORDER BY priority DESC on a column that stores enum names.
        List<String> subjects = tickets.findAll(Sort.by(Sort.Direction.DESC, "priority"))
                .stream().map(Ticket::getSubject).toList();

        // U > M > L > H as strings: "high" ends up last, below "low".
        assertThat(subjects).containsExactly("urgent", "medium", "low", "high");
    }

    @Test
    void loadingCommentsLazilyForEachTicketCausesNPlusOneQueries() {
        for (int i = 1; i <= 3; i++) {
            Ticket ticket = save("ticket " + i, Priority.LOW, "a@example.com");
            ticket.addComment("agent", "Reply to " + i);
        }
        entityManager.flush();
        entityManager.clear();
        Statistics stats = statistics();

        stats.clear();
        tickets.findAll().forEach(t -> t.getComments().size()); // touch each lazy collection
        long naive = stats.getPrepareStatementCount();

        entityManager.clear();
        stats.clear();
        tickets.findWithCommentsByStatusIn(Status.ACTIVE).forEach(t -> t.getComments().size());
        long withEntityGraph = stats.getPrepareStatementCount();

        assertThat(naive).isEqualTo(4);            // 1 for the tickets + 1 per ticket
        assertThat(withEntityGraph).isEqualTo(1);  // one query with a join
    }

    private Statistics statistics() {
        return entityManager.getEntityManagerFactory()
                .unwrap(SessionFactory.class).getStatistics();
    }

    @Test
    void countsActiveTicketsByPriority() {
        save("u1", Priority.URGENT, "a@example.com");
        save("u2", Priority.URGENT, "a@example.com");
        Ticket closed = save("l1", Priority.LOW, "a@example.com");
        closed.moveTo(Status.CLOSED);
        entityManager.flush();

        assertThat(tickets.countActiveByPriority(Status.ACTIVE))
                .containsExactly(new PriorityCount(Priority.URGENT, 2));
    }
}
