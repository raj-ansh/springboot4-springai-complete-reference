package com.supporthub.reactive;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * RSocket handlers for the four interaction models. RSocket is a binary protocol
 * with built-in back-pressure; it runs over TCP (port 7000 here) or WebSocket.
 */
@Controller
public class TicketRSocketController {

    private final LiveTicketService service;
    private final List<Long> acknowledged = new CopyOnWriteArrayList<>();

    public TicketRSocketController(LiveTicketService service) {
        this.service = service;
    }

    /** Request-response: one request, one reply. */
    @MessageMapping("ticket.{id}")
    public Mono<LiveTicket> ticket(@DestinationVariable long id) {
        return service.find(id);
    }

    /** Request-stream: one request, a stream of replies. */
    @MessageMapping("tickets.open")
    public Flux<LiveTicket> openTickets() {
        return service.open();
    }

    /** Fire-and-forget: one request, no reply at all. */
    @MessageMapping("ticket.ack")
    public Mono<Void> acknowledge(Long id) {
        acknowledged.add(id);
        return Mono.empty();
    }

    /** Channel: a stream in, a stream out (here: ids in, tickets out). */
    @MessageMapping("tickets.lookup")
    public Flux<LiveTicket> lookup(Flux<Long> ids) {
        return ids.concatMap(service::find);
    }

    public List<Long> acknowledged() {
        return List.copyOf(acknowledged);
    }
}
