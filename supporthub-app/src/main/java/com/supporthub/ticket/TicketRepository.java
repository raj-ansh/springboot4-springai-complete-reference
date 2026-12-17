package com.supporthub.ticket;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Persistence operations for tickets. Spring Data JPA generates the implementation.
 */
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    /** Derived query: Spring Data parses the method name into JPQL. */
    Page<TicketSummary> findByRequesterEmailOrderByCreatedAtDesc(String requesterEmail,
                                                                 Pageable pageable);

    /**
     * The agent queue: most urgent first, then oldest first.
     * Priority is stored as a STRING, so "order by priority" would sort alphabetically
     * (HIGH, LOW, MEDIUM, URGENT). The CASE expression sorts by business meaning instead.
     */
    @Query(value = """
            select t from Ticket t
            where t.status in :statuses
            order by case t.priority
                       when com.supporthub.ticket.Priority.URGENT then 0
                       when com.supporthub.ticket.Priority.HIGH then 1
                       when com.supporthub.ticket.Priority.MEDIUM then 2
                       else 3 end,
                     t.createdAt asc
            """,
            countQuery = "select count(t) from Ticket t where t.status in :statuses")
    Page<Ticket> findQueue(@Param("statuses") Collection<Status> statuses, Pageable pageable);

    long countByStatusIn(Collection<Status> statuses);

    /** Loads a ticket and its comments in one query, avoiding the N+1 problem. */
    @EntityGraph(attributePaths = "comments")
    Optional<Ticket> findWithCommentsById(Long id);

    /** The same idea for a list: one query fetches the tickets and all their comments. */
    @EntityGraph(attributePaths = "comments")
    List<Ticket> findWithCommentsByStatusIn(Collection<Status> statuses);

    /** A JPQL constructor expression that aggregates directly into a record. */
    @Query("""
            select new com.supporthub.ticket.PriorityCount(t.priority, count(t))
            from Ticket t
            where t.status in :statuses
            group by t.priority
            """)
    List<PriorityCount> countActiveByPriority(@Param("statuses") Collection<Status> statuses);
}
