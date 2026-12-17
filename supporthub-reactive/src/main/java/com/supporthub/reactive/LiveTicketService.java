package com.supporthub.reactive;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

import java.time.Duration;

/**
 * Reactive service. Every method returns immediately with a Mono or Flux describing the
 * work; nothing runs until a subscriber (WebFlux, RSocket or a test) subscribes.
 */
@Service
public class LiveTicketService {

    private final LiveTicketRepository tickets;
    private final AgentRepository agents;

    /** A hot stream of changes, shared by every dashboard that is connected. */
    private final Sinks.Many<LiveTicket> changes = Sinks.many().multicast().directBestEffort();

    public LiveTicketService(LiveTicketRepository tickets, AgentRepository agents) {
        this.tickets = tickets;
        this.agents = agents;
    }

    public Mono<LiveTicket> open(String subject, String priority) {
        return tickets.save(LiveTicket.open(subject, priority))
                      .doOnNext(changes::tryEmitNext);
    }

    public Mono<LiveTicket> find(long id) {
        return tickets.findById(id);
    }

    public Flux<LiveTicket> open() {
        return tickets.findByStatusOrderByCreatedAtDesc("OPEN");
    }

    /** Reads the ticket and the agent, then writes: all inside one reactive transaction. */
    @Transactional
    public Mono<LiveTicket> assign(long ticketId, long agentId) {
        return Mono.zip(tickets.findById(ticketId), agents.findById(agentId))
                   .switchIfEmpty(Mono.error(
                           new IllegalArgumentException("Unknown ticket or agent")))
                   .flatMap(pair -> tickets.save(pair.getT1().assignedTo(pair.getT2().id())))
                   .doOnNext(changes::tryEmitNext);
    }

    /** Live updates for dashboards, plus a heartbeat so idle connections stay open. */
    public Flux<LiveTicket> changes() {
        return changes.asFlux();
    }

    public Flux<Long> heartbeat(Duration every) {
        return Flux.interval(every);
    }

    public Mono<Long> activeCount() {
        return tickets.countActive();
    }
}
