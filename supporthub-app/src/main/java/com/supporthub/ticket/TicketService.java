package com.supporthub.ticket;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/**
 * Application service for tickets. It defines transaction boundaries, enforces
 * method-level security and publishes domain events. Controllers, the REST API and
 * the email flow all call this class, so business rules are not duplicated.
 */
@Service
@Transactional(readOnly = true)
public class TicketService {

    private final TicketRepository tickets;
    private final ApplicationEventPublisher events;

    public TicketService(TicketRepository tickets, ApplicationEventPublisher events) {
        this.tickets = tickets;
        this.events = events;
    }

    @Transactional
    public Ticket open(NewTicket request) {
        Ticket ticket = new Ticket(request.subject().strip(), request.description().strip(),
                request.priority(), request.category(),
                request.requesterEmail().strip().toLowerCase());
        Ticket saved = tickets.save(ticket);
        events.publishEvent(TicketOpened.from(saved));
        return saved;
    }

    public Ticket get(long id) {
        return tickets.findWithCommentsById(id)
                      .orElseThrow(() -> new TicketNotFoundException(id));
    }

    /** Customers may only see their own tickets; anything else looks like "not found". */
    public Ticket getForRequester(long id, String requesterEmail) {
        Ticket ticket = get(id);
        if (!ticket.getRequesterEmail().equalsIgnoreCase(requesterEmail)) {
            throw new TicketNotFoundException(id);
        }
        return ticket;
    }

    public Page<TicketSummary> ticketsFor(String requesterEmail, Pageable pageable) {
        return tickets.findByRequesterEmailOrderByCreatedAtDesc(
                requesterEmail.toLowerCase(), pageable);
    }

    /** Agents (people) or API clients holding the tickets.read scope (machines). */
    @PreAuthorize("hasRole('AGENT') or hasAuthority('SCOPE_tickets.read')")
    public Page<Ticket> queue(Pageable pageable) {
        return tickets.findQueue(Status.ACTIVE, pageable);
    }

    @Transactional
    @PreAuthorize("hasRole('AGENT') or hasAuthority('SCOPE_tickets.write')")
    public Ticket assign(long id, String agentUsername) {
        Ticket ticket = get(id);
        ticket.assignTo(agentUsername);
        return ticket;
    }

    @Transactional
    @PreAuthorize("hasRole('AGENT') or hasAuthority('SCOPE_tickets.write')")
    public Ticket changeStatus(long id, Status next) {
        Ticket ticket = get(id);
        ticket.moveTo(next);
        return ticket;
    }

    @Transactional
    public Comment comment(long id, String author, String body) {
        return get(id).addComment(author, body);
    }

    public List<PriorityCount> activeByPriority() {
        return tickets.countActiveByPriority(Status.ACTIVE).stream()
                .sorted(Comparator.comparing(PriorityCount::priority).reversed())
                .toList();
    }

    public long activeCount() {
        return tickets.countByStatusIn(Status.ACTIVE);
    }
}
