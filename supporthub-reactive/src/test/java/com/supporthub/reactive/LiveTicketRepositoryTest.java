package com.supporthub.reactive;

import io.r2dbc.spi.ConnectionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.r2dbc.test.autoconfigure.DataR2dbcTest;
import org.springframework.r2dbc.connection.R2dbcTransactionManager;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

@DataR2dbcTest
class LiveTicketRepositoryTest {

    @Autowired
    LiveTicketRepository tickets;

    @Autowired
    ConnectionFactory connectionFactory;

    @Test
    void savesAndQueriesReactively() {
        var flow = tickets.deleteAll()
                .thenMany(tickets.saveAll(List.of(
                        LiveTicket.open("A", "LOW"),
                        LiveTicket.open("B", "HIGH").withStatus("CLOSED"))))
                .thenMany(tickets.findByStatusOrderByCreatedAtDesc("OPEN"))
                .map(LiveTicket::subject);

        StepVerifier.create(flow).expectNext("A").verifyComplete();
        StepVerifier.create(tickets.countActive()).expectNext(1L).verifyComplete();
    }

    @Test
    void aFailedReactiveTransactionRollsBack() {
        var transactions = TransactionalOperator.create(
                new R2dbcTransactionManager(connectionFactory));

        Mono<LiveTicket> doomed = tickets.save(LiveTicket.open("Doomed", "LOW"))
                .then(Mono.error(new IllegalStateException("payment check failed")));

        StepVerifier.create(doomed.as(transactions::transactional))
                .expectErrorMessage("payment check failed")
                .verify();
        StepVerifier.create(tickets.findAll().filter(t -> t.subject().equals("Doomed")))
                .verifyComplete();   // nothing was saved
    }
}
