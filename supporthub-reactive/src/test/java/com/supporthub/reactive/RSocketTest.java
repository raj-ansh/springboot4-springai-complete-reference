package com.supporthub.reactive;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.rsocket.server.LocalRSocketServerPort;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.messaging.rsocket.RSocketRequester;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(properties = "spring.rsocket.server.port=0")
class RSocketTest {

    @LocalRSocketServerPort
    int port;

    @Autowired RSocketRequester.Builder builder;
    @Autowired LiveTicketService service;
    @Autowired TicketRSocketController controller;

    RSocketRequester requester;

    @BeforeEach
    void connect() {
        requester = builder.tcp("localhost", port);
    }

    @AfterEach
    void disconnect() {
        requester.dispose();
    }

    @Test
    void allFourInteractionModels() {
        LiveTicket a = service.open("RSocket A", "LOW").block();
        LiveTicket b = service.open("RSocket B", "HIGH").block();

        // request-response
        Mono<LiveTicket> reply = requester.route("ticket.{id}", a.id())
                .retrieveMono(LiveTicket.class);
        StepVerifier.create(reply)
                .assertNext(t -> assertThat(t.subject()).isEqualTo("RSocket A"))
                .verifyComplete();

        // request-stream
        StepVerifier.create(requester.route("tickets.open").retrieveFlux(LiveTicket.class)
                        .map(LiveTicket::subject).collectList())
                .assertNext(list -> assertThat(list).contains("RSocket A", "RSocket B"))
                .verifyComplete();

        // fire-and-forget
        StepVerifier.create(requester.route("ticket.ack").data(a.id()).send()).verifyComplete();
        await().atMost(Duration.ofSeconds(5))
                .until(() -> controller.acknowledged().contains(a.id()));

        // channel
        StepVerifier.create(requester.route("tickets.lookup").data(Flux.just(b.id(), a.id()))
                        .retrieveFlux(LiveTicket.class).map(LiveTicket::subject))
                .expectNext("RSocket B", "RSocket A")
                .verifyComplete();
    }
}
