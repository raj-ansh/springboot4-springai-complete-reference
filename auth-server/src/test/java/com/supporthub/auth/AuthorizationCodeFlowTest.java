package com.supporthub.auth;

import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

/** The mobile app's flow: authorization code with PKCE, consent, then a token. */
@SpringBootTest
@AutoConfigureMockMvc
class AuthorizationCodeFlowTest {

    static final String REDIRECT_URI = "com.supporthub.mobile:/oauth2/callback";
    static final String AUTHORIZE = "/oauth2/authorize?response_type=code"
            + "&client_id=supporthub-mobile&redirect_uri={redirect}";

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JWKSource<SecurityContext> jwkSource;

    @Test
    void userConsentsAndTheAppExchangesTheCodeWithItsVerifier() throws Exception {
        String verifier = randomVerifier();
        // A real sign-in: ID tokens need the authentication time it records.
        MockHttpSession agent = signIn("arjun@supporthub.example", "demo-agent-pass");

        // 1. The app sends the signed-in user to the authorization endpoint.
        // The endpoint reads GET parameters from the query string only.
        MvcTestResult consentPage = mvc.get().uri(AUTHORIZE
                        + "&scope={scope}&state={state}"
                        + "&code_challenge={challenge}&code_challenge_method=S256",
                        REDIRECT_URI, "openid tickets.read", "app-state-1",
                        challengeFor(verifier))
                .session(agent).exchange();
        assertThat(consentPage).hasStatusOk();

        // 2. The user approves the requested scope on the consent page.
        MvcTestResult approved = mvc.post().uri("/oauth2/authorize")
                .param("client_id", "supporthub-mobile")
                .param("state", hiddenState(consentPage))
                .param("scope", "tickets.read")
                .session(agent).with(csrf()).exchange();
        assertThat(approved).hasStatus3xxRedirection();
        var callback = UriComponentsBuilder
                .fromUriString(approved.getResponse().getRedirectedUrl()).build();
        assertThat(callback.getQueryParams().getFirst("state")).isEqualTo("app-state-1");
        String code = callback.getQueryParams().getFirst("code");

        // 3. The app exchanges the code; only it knows the verifier.
        MvcTestResult tokens = mvc.post().uri("/oauth2/token")
                .param("grant_type", "authorization_code")
                .param("code", code)
                .param("redirect_uri", REDIRECT_URI)
                .param("client_id", "supporthub-mobile")
                .param("code_verifier", verifier)
                .exchange();
        assertThat(tokens).hasStatusOk();
        JsonNode body = json(tokens);
        assertThat(body.has("id_token")).isTrue();
        assertThat(body.has("refresh_token"))
                .as("public clients get no refresh token by default").isFalse();

        Jwt accessToken = NimbusJwtDecoder.withJwkSource(jwkSource).build()
                .decode(body.get("access_token").asString());
        assertThat(accessToken.getSubject()).isEqualTo("arjun@supporthub.example");
        assertThat(accessToken.getClaimAsStringList("scope"))
                .containsExactlyInAnyOrder("openid", "tickets.read");
        assertThat(accessToken.getClaimAsStringList("roles")).containsExactly("ROLE_AGENT");
    }

    @Test
    void theMobileAppMustUsePkce() {
        MvcTestResult result = mvc.get()
                .uri(AUTHORIZE + "&scope=tickets.read", REDIRECT_URI)
                .with(user("arjun@supporthub.example").roles("AGENT")).exchange();
        assertThat(result).hasStatus3xxRedirection();
        assertThat(result.getResponse().getRedirectedUrl())
                .startsWith(REDIRECT_URI + "?error=invalid_request");
    }

    private MockHttpSession signIn(String username, String password) {
        MvcTestResult login = mvc.post().uri("/login")
                .param("username", username).param("password", password)
                .with(csrf()).exchange();
        assertThat(login).hasStatus3xxRedirection();
        return (MockHttpSession) login.getRequest().getSession(false);
    }

    private static String randomVerifier() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String challengeFor(String verifier) throws Exception {
        byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(verifier.getBytes(StandardCharsets.US_ASCII));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
    }

    private static String hiddenState(MvcTestResult page) throws Exception {
        var matcher = Pattern.compile("name=\"state\" value=\"([^\"]+)\"")
                .matcher(page.getResponse().getContentAsString());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    private static JsonNode json(MvcTestResult result) throws Exception {
        return JsonMapper.builder().build()
                .readTree(result.getResponse().getContentAsString());
    }
}
