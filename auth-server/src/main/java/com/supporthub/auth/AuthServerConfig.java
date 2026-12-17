package com.supporthub.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;

import java.util.stream.Collectors;

/**
 * Spring Boot auto-configures the authorization server endpoints and security filter
 * chains from application.yml, and generates an RSA signing key in memory at startup
 * (fine for development; production needs a persistent key). This class only adds:
 * <ul>
 *   <li>people who can sign in (for the authorization code flow), and</li>
 *   <li>a customizer that copies the user's roles into access tokens.</li>
 * </ul>
 */
@Configuration
public class AuthServerConfig {

    /** Demo users. A real server would load them from the SupportHub user database. */
    @Bean
    UserDetailsService users() {
        return new InMemoryUserDetailsManager(
                User.withUsername("arjun@supporthub.example")
                        .password("{noop}demo-agent-pass").roles("AGENT").build(),
                User.withUsername("carla@customer.example")
                        .password("{noop}demo-customer-pass").roles("CUSTOMER").build());
    }

    /** Adds a "roles" claim to access tokens issued on behalf of a user. */
    @Bean
    OAuth2TokenCustomizer<JwtEncodingContext> rolesClaim() {
        return context -> {
            if (OAuth2TokenType.ACCESS_TOKEN.equals(context.getTokenType())
                    && context.getPrincipal().getAuthorities() != null) {
                var roles = context.getPrincipal().getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .filter(a -> a.startsWith("ROLE_"))
                        .collect(Collectors.toSet());
                if (!roles.isEmpty()) {
                    context.getClaims().claim("roles", roles);
                }
            }
        };
    }
}
