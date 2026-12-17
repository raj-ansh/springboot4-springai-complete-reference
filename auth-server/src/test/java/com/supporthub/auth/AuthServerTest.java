package com.supporthub.auth;

import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
class AuthServerTest {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JWKSource<SecurityContext> jwkSource;

    private static String basic(String id, String secret) {
        byte[] credentials = (id + ":" + secret).getBytes(StandardCharsets.UTF_8);
        return "Basic " + Base64.getEncoder().encodeToString(credentials);
    }

    @Test
    void publishesDiscoveryMetadata() {
        assertThat(mvc.get().uri("/.well-known/openid-configuration"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.issuer").isEqualTo("http://localhost:9000");
        assertThat(mvc.get().uri("/oauth2/jwks"))
                .hasStatusOk().bodyJson().hasPath("$.keys[0].kid");
    }

    @Test
    void clientCredentialsGrantIssuesASignedJwtWithScopes() throws Exception {
        var result = mvc.post().uri("/oauth2/token")
                .header("Authorization", basic("billing-integration", "billing-secret"))
                .param("grant_type", "client_credentials")
                .param("scope", "tickets.read")
                .exchange();
        assertThat(result).hasStatusOk();

        Jwt jwt = decode(json(result).get("access_token").asString());
        assertThat(jwt.getSubject()).isEqualTo("billing-integration");
        assertThat(jwt.getClaimAsStringList("scope")).containsExactly("tickets.read");
        assertThat(jwt.getIssuer().toString()).isEqualTo("http://localhost:9000");
    }

    @Test
    void wrongSecretIsRejected() {
        assertThat(mvc.post().uri("/oauth2/token")
                .header("Authorization", basic("billing-integration", "wrong"))
                .param("grant_type", "client_credentials"))
                .hasStatus(401);
    }

    @Test
    void clientsCannotRequestScopesTheyWereNotGranted() {
        assertThat(mvc.post().uri("/oauth2/token")
                .header("Authorization", basic("billing-integration", "billing-secret"))
                .param("grant_type", "client_credentials")
                .param("scope", "admin"))
                .hasStatus(400)
                .bodyJson().extractingPath("$.error").isEqualTo("invalid_scope");
    }

    private Jwt decode(String token) {
        JwtDecoder decoder = NimbusJwtDecoder.withJwkSource(jwkSource).build();
        return decoder.decode(token);
    }

    private static JsonNode json(MvcTestResult result) throws Exception {
        return JsonMapper.builder().build()
                .readTree(result.getResponse().getContentAsString());
    }
}
