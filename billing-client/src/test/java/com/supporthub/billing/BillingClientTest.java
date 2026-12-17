package com.supporthub.billing;

import com.sun.net.httpserver.HttpServer;
import com.supporthub.auth.AuthServerApplication;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the real authorization server from Chapter 12 in the same JVM, and a tiny
 * HTTP server in place of the SupportHub API that records the headers it receives.
 */
@SpringBootTest(args = "--spring.main.banner-mode=off")
class BillingClientTest {

    static ConfigurableApplicationContext authServer;
    static HttpServer api;
    static final List<String> authorizationHeaders = new CopyOnWriteArrayList<>();

    @DynamicPropertySource
    static void servers(DynamicPropertyRegistry registry) throws IOException {
        authServer = new SpringApplicationBuilder(AuthServerApplication.class)
                .run("--server.port=0", "--spring.main.banner-mode=off",
                        "--spring.config.location=" + authServerConfig());
        api = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        api.createContext("/api/tickets/", exchange -> {
            authorizationHeaders.add(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] body = """
                    {"id":42,"subject":"Charged twice","status":"OPEN","priority":"HIGH"}"""
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        api.start();

        registry.add("BILLING_CLIENT_SECRET", () -> "billing-secret");
        registry.add("SUPPORTHUB_AUTH_URL", BillingClientTest::authServerUrl);
        registry.add("SUPPORTHUB_API_URL",
                () -> "http://localhost:" + api.getAddress().getPort());
    }

    @Autowired
    SupportHubTickets tickets;

    @Test
    void callsTheApiWithAnAccessTokenAndReusesIt() {
        var first = tickets.ticket(42);
        var second = tickets.ticket(42);

        assertThat(first.subject()).isEqualTo("Charged twice");
        assertThat(second).isEqualTo(first);
        assertThat(authorizationHeaders).hasSize(2).allMatch(h -> h.startsWith("Bearer "));
        assertThat(authorizationHeaders.get(1))
                .as("the cached token is reused until it expires")
                .isEqualTo(authorizationHeaders.get(0));

        String token = authorizationHeaders.get(0).substring("Bearer ".length());
        Jwt jwt = NimbusJwtDecoder.withJwkSetUri(authServerUrl() + "/oauth2/jwks")
                .build().decode(token);
        assertThat(jwt.getSubject()).isEqualTo("billing-integration");
        assertThat(jwt.getClaimAsStringList("scope")).containsExactly("tickets.read");
    }

    @AfterAll
    static void stopServers() {
        api.stop(0);
        authServer.close();
    }

    private static String authServerUrl() {
        return "http://localhost:"
                + authServer.getEnvironment().getProperty("local.server.port");
    }

    /** Both modules have an application.yml; pick the authorization server's file. */
    private static String authServerConfig() throws IOException {
        var urls = Collections.list(BillingClientTest.class.getClassLoader()
                .getResources("application.yml"));
        return urls.stream().map(URL::toString)
                .filter(url -> url.contains("auth-server"))
                .findFirst().orElseThrow();
    }
}
