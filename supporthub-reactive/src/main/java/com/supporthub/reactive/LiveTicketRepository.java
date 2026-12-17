package com.supporthub.reactive;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface LiveTicketRepository extends ReactiveCrudRepository<LiveTicket, Long> {

    Flux<LiveTicket> findByStatusOrderByCreatedAtDesc(String status);

    Flux<LiveTicket> findByAgentId(Long agentId);

    @Query("select count(*) from live_ticket where status in ('OPEN', 'IN_PROGRESS')")
    Mono<Long> countActive();
}
