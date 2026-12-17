package com.supporthub.security;

import com.supporthub.ticket.TicketService;
import com.supporthub.user.AppUserRepository;
import com.supporthub.user.RegistrationForm;
import com.supporthub.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;

/**
 * Security tested through the real application: the JPA user store, the password
 * encoder, the form login filter, method security and the response headers.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    @Autowired MockMvcTester mvc;
    @Autowired UserService userService;
    @Autowired AppUserRepository users;
    @Autowired TicketService tickets;

    @Test
    void aNewCustomerCanRegisterAndSignIn() {
        assertThat(mvc.post().uri("/register").with(csrf())
                .param("email", "Erin@Customer.example")
                .param("displayName", "Erin")
                .param("password", "correct horse battery")
                .param("confirmPassword", "correct horse battery"))
                .hasRedirectedUrl("/login");

        assertThat(mvc.perform(formLogin().user("erin@customer.example")
                        .password("correct horse battery")))
                .hasRedirectedUrl("/tickets")
                .matches(authenticated().withUsername("erin@customer.example")
                        .withRoles("CUSTOMER"));
    }

    @Test
    void wrongPasswordsAndUnknownUsersLookTheSame() {
        assertThat(mvc.perform(formLogin().user("carla@customer.example").password("wrong")))
                .hasRedirectedUrl("/login?error")
                .matches(unauthenticated());
        assertThat(mvc.perform(formLogin().user("nobody@customer.example").password("wrong")))
                .hasRedirectedUrl("/login?error")
                .matches(unauthenticated());
    }

    @Test
    void passwordsAreStoredAsSaltedBcryptHashes() {
        String password = "the same long password";
        userService.registerCustomer(
                new RegistrationForm("finn@customer.example", "Finn", password, password));
        userService.registerCustomer(
                new RegistrationForm("gale@customer.example", "Gale", password, password));

        String finn = users.findByEmailIgnoreCase("finn@customer.example")
                .orElseThrow().getPasswordHash();
        String gale = users.findByEmailIgnoreCase("gale@customer.example")
                .orElseThrow().getPasswordHash();

        assertThat(finn).startsWith("{bcrypt}$2a$10$").doesNotContain(password);
        assertThat(finn).isNotEqualTo(gale); // a random salt per hash
    }

    @Test
    void rememberMeSetsALongLivedCookie() {
        assertThat(mvc.post().uri("/login").with(csrf())
                .param("username", "carla@customer.example")
                .param("password", "demo-customer-pass")
                .param("remember-me", "on"))
                .hasRedirectedUrl("/tickets")
                .cookies().containsCookie("remember-me");
    }

    @Test
    @WithMockUser(username = "carla@customer.example", roles = "CUSTOMER")
    void methodSecurityProtectsTheServiceLayerToo() {
        assertThatThrownBy(() -> tickets.queue(PageRequest.of(0, 10)))
                .isInstanceOf(AuthorizationDeniedException.class)
                .hasMessage("Access Denied");
    }

    @Test
    @WithMockUser(username = "arjun@supporthub.example", roles = "AGENT")
    void agentsMayReadTheQueue() {
        assertThat(tickets.queue(PageRequest.of(0, 10))).isNotEmpty();
    }

    @Test
    @WithMockUser(username = "ada@supporthub.example", roles = "ADMIN")
    void templatesApplyTheRoleHierarchyToo() {
        assertThat(mvc.get().uri("/"))
                .hasStatusOk()
                .bodyText().contains("Agent queue");
    }

    @Test
    void thymeleafAddsTheCsrfTokenToPostForms() {
        assertThat(mvc.get().uri("/login"))
                .hasStatusOk()
                .bodyText().contains("<input type=\"hidden\" name=\"_csrf\"");
    }

    @Test
    void responsesCarrySecurityHeaders() {
        assertThat(mvc.get().uri("/"))
                .hasStatusOk()
                .headers()
                .hasValue("X-Content-Type-Options", "nosniff")
                .hasValue("X-Frame-Options", "DENY")
                .hasValue("Content-Security-Policy", "default-src 'self'; img-src 'self' data:; "
                        + "style-src 'self'; frame-ancestors 'none'");
    }
}
