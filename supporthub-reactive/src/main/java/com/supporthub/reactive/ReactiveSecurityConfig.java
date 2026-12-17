package com.supporthub.reactive;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.userdetails.MapReactiveUserDetailsService;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Reactive security uses {@link SecurityWebFilterChain} and {@link ServerHttpSecurity},
 * the WebFlux counterparts of SecurityFilterChain and HttpSecurity.
 */
@Configuration
@EnableWebFluxSecurity
public class ReactiveSecurityConfig {

    @Bean
    SecurityWebFilterChain apiSecurity(ServerHttpSecurity http) {
        return http
                .authorizeExchange(ex -> ex
                        .pathMatchers(HttpMethod.GET, "/api/**").authenticated()
                        .pathMatchers("/api/**").hasRole("AGENT")
                        .anyExchange().permitAll())
                .httpBasic(Customizer.withDefaults())
                // A stateless JSON API with Basic authentication: no cookies, no CSRF risk.
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .build();
    }

    /** Demo users only. In production use a real user store, or OAuth 2 (Chapter 12). */
    @Bean
    MapReactiveUserDetailsService users() {
        return new MapReactiveUserDetailsService(
                User.withUsername("viewer").password("{noop}viewer-pass")
                        .roles("VIEWER").build(),
                User.withUsername("agent").password("{noop}agent-pass")
                        .roles("AGENT").build());
    }
}
