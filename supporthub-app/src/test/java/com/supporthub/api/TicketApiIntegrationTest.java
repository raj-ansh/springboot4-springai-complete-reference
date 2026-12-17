package com.supporthub.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/**
 * The API against the real service, repository and database. The slice test mocks
 * the service, so it cannot catch problems such as lazy loading outside a transaction.
 */
@SpringBootTest
@AutoConfigureMockMvc
class TicketApiIntegrationTest {

    @Autowired MockMvcTester mvc;

    @Test
    void theQueueIsAStablePagedJsonStructure() {
        assertThat(mvc.get().uri("/api/tickets?size=2")
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_tickets.read"))))
                .hasStatusOk()
                .bodyJson()
                .hasPath("$.content[0].subject")
                .doesNotHavePath("$.content[0].comments")
                .hasPathSatisfying("$.page.size", size -> assertThat(size).isEqualTo(2))
                .hasPath("$.page.totalElements");
    }

    @Test
    void unauthenticatedCallsPointToTheResourceMetadata() {
        String metadata = "http://localhost/.well-known/oauth-protected-resource";
        assertThat(mvc.get().uri("/api/tickets"))
                .hasStatus(401)
                .headers().hasValue("WWW-Authenticate",
                        "Bearer resource_metadata=\"" + metadata + "\"");
        assertThat(mvc.get().uri(metadata))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.authorization_servers").asArray()
                .containsExactly("http://localhost:9000");
    }
}
