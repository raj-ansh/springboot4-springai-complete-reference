package com.supporthub.client;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercises the real HTTP service client, Boot's "directory" client group,
 * {@code @Retryable} and the fallback logic against a tiny in-process HTTP server.
 */
@SpringBootTest(properties = "spring.flyway.locations=classpath:db/migration")
class CustomerTierServiceTest {

    static final HttpServer server;
    static final AtomicInteger calls = new AtomicInteger();
    static volatile int nextStatus = 200;

    static {
        try {
            server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.createContext("/customers/", exchange -> {
            calls.incrementAndGet();
            byte[] body = """
                    {"email":"vip@customer.example","company":"Acme",
                     "tier":"ENTERPRISE","since":"2019"}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            if (nextStatus == 200) {
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            } else {
                exchange.sendResponseHeaders(nextStatus, -1);
            }
            exchange.close();
        });
        server.start();
    }

    @DynamicPropertySource
    static void directoryUrl(DynamicPropertyRegistry registry) {
        registry.add("supporthub.directory.base-url",
                () -> "http://localhost:" + server.getAddress().getPort());
    }

    @AfterAll
    static void stop() {
        server.stop(0);
    }

    @Autowired
    CustomerTierService tiers;

    @BeforeEach
    void reset() {
        calls.set(0);
        nextStatus = 200;
    }

    @Test
    void readsTheTierAndIgnoresUnknownFields() {
        assertThat(tiers.tierOf("vip@customer.example"))
                .isEqualTo(CustomerProfile.Tier.ENTERPRISE);
        assertThat(calls).hasValue(1);
    }

    @Test
    void notFoundMeansStandardWithoutRetrying() {
        nextStatus = 404;
        assertThat(tiers.tierOf("new@customer.example"))
                .isEqualTo(CustomerProfile.Tier.STANDARD);
        assertThat(calls).hasValue(1);
    }

    @Test
    void serverErrorsAreRetriedThenFallBack() {
        nextStatus = 503;
        assertThat(tiers.tierOf("vip@customer.example"))
                .isEqualTo(CustomerProfile.Tier.STANDARD);
        assertThat(calls).hasValue(3); // first attempt + 2 retries
    }
}
