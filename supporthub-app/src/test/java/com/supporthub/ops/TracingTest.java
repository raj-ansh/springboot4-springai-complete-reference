package com.supporthub.ops;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.sun.net.httpserver.HttpServer;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import io.micrometer.tracing.Tracer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/**
 * One trace follows an urgent ticket from the HTTP request, through JMS, into the
 * listener that pages the on-call agent, on a different thread.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class TracingTest {

    static final String TRACE_ID = "4bf92f3577b34da6a3ce929d0e0e4736";

    @Autowired MockMvcTester mvc;
    @Autowired RestClient.Builder restClients;
    @Autowired ObservationRegistry observations;
    @Autowired Tracer tracer;

    @Test
    void theCallersTraceReachesTheJmsListenersLogLine(CapturedOutput output) {
        assertThat(mvc.post().uri("/api/tickets")
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_tickets.write")))
                .header("traceparent", "00-" + TRACE_ID + "-00f067aa0ba902b7-01")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"subject":"Payments are failing","priority":"URGENT",
                         "description":"Every card payment fails with a timeout.",
                         "category":"BILLING","requesterEmail":"ops@customer.example"}
                        """))
                .hasStatus(201);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(output.getOut()).contains("Paging on-call agent"));
        String paging = output.getOut().lines()
                .filter(line -> line.contains("Paging on-call agent"))
                .reduce((first, last) -> last).orElseThrow();
        assertThat(paging).contains(TRACE_ID);
    }

    @Test
    void outgoingCallsCarryTheTraceInATraceparentHeader() throws IOException {
        List<String> received = new CopyOnWriteArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            received.add(exchange.getRequestHeaders().getFirst("traceparent"));
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.start();
        try {
            RestClient client = restClients
                    .baseUrl("http://localhost:" + server.getAddress().getPort())
                    .build();
            String traceId = Observation.createNotStarted("billing.sync", observations)
                    .observe(() -> {
                        client.get().uri("/ping").retrieve().toBodilessEntity();
                        return tracer.currentSpan().context().traceId();
                    });

            // version 00, our trace id, the client span id, flags 03 = sampled + random id
            assertThat(received).singleElement().asString()
                    .matches("00-" + traceId + "-[0-9a-f]{16}-03");
        }
        finally {
            server.stop(0);
        }
    }
}
