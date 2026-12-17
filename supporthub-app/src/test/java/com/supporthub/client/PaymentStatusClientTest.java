package com.supporthub.client;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * A client slice test: only the client and an auto-configured RestClient.Builder,
 * bound to a MockRestServiceServer that verifies requests and returns canned responses.
 */
@RestClientTest(PaymentStatusClient.class)
@TestPropertySource(properties = "supporthub.payment-status-url=https://status.test")
class PaymentStatusClientTest {

    @Autowired PaymentStatusClient client;
    @Autowired MockRestServiceServer server;

    @Test
    void readsTheStatusAndIgnoresUnknownFields() {
        server.expect(requestTo("https://status.test/api/v2/status"))
                .andExpect(method(GET))
                .andExpect(header("Accept", MediaType.APPLICATION_JSON_VALUE))
                .andRespond(withSuccess("""
                        {"indicator":"major","description":"Card payments failing",
                         "updatedAt":"2026-12-13T09:00:00Z","region":"eu-west"}
                        """, MediaType.APPLICATION_JSON));

        assertThat(client.currentStatus()).hasValueSatisfying(status -> {
            assertThat(status.operational()).isFalse();
            assertThat(status.updatedAt()).isEqualTo(Instant.parse("2026-12-13T09:00:00Z"));
        });
        server.verify();
    }

    @Test
    void anUnavailableStatusPageMeansUnknown() {
        server.expect(requestTo("https://status.test/api/v2/status"))
                .andRespond(withServerError());

        assertThat(client.currentStatus()).isEmpty();
        server.verify();
    }
}
