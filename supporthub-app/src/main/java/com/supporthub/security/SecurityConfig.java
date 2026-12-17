package com.supporthub.security;

import com.supporthub.config.SupportHubProperties;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.EndpointRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Two security filter chains:
 * <ol>
 *   <li>{@code /api/**}: stateless, OAuth 2 bearer tokens (JWT), scope-based rules.</li>
 *   <li>Everything else: browser sessions with form login, CSRF protection and roles.</li>
 * </ol>
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain apiSecurity(HttpSecurity http,
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuer)
            throws Exception {
        http
            // The API, plus the metadata document that its 401 responses point to
            .securityMatcher("/api/**", "/.well-known/oauth-protected-resource/**")
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, "/api/**").hasAuthority("SCOPE_tickets.read")
                .anyRequest().hasAuthority("SCOPE_tickets.write"))
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(Customizer.withDefaults())
                // Tells clients where to get tokens and which scopes exist (RFC 9728)
                .protectedResourceMetadata(metadata -> metadata
                    .protectedResourceMetadataCustomizer(resource -> resource
                        .resourceName("SupportHub API")
                        .authorizationServer(issuer)
                        .scope("tickets.read")
                        .scope("tickets.write"))))
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // Browsers do not send bearer tokens automatically, so CSRF does not apply.
            .csrf(csrf -> csrf.disable());
        return http.build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain webSecurity(HttpSecurity http, UserDetailsService userDetailsService,
                                    SupportHubProperties properties) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login", "/register", "/error").permitAll()
                .requestMatchers("/css/**", "/favicon.ico").permitAll()
                .requestMatchers(EndpointRequest.to("health", "info")).permitAll()
                .requestMatchers(EndpointRequest.toAnyEndpoint()).hasRole("ADMIN")
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                    .hasRole("AGENT")
                .requestMatchers("/agent/**").hasRole("AGENT")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/tickets", false)
                .permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/?logout"))
            .rememberMe(remember -> remember
                .userDetailsService(userDetailsService)
                .key(properties.security().rememberMeKey()))
            .headers(headers -> headers
                .contentSecurityPolicy(csp -> csp.policyDirectives("""
                    default-src 'self'; img-src 'self' data:; style-src 'self'; \
                    frame-ancestors 'none'""")));
        return http.build();
    }

    /** ADMIN can do everything an AGENT can, and an AGENT everything a CUSTOMER can. */
    @Bean
    static RoleHierarchy roleHierarchy() {
        return RoleHierarchyImpl.withDefaultRolePrefix()
                .role("ADMIN").implies("AGENT")
                .role("AGENT").implies("CUSTOMER")
                .build();
    }

    /** Encodes with bcrypt today, but can still verify older {id}-prefixed hashes. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
