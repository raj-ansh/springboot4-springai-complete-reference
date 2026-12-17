package com.supporthub.billing;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.client.support.OAuth2RestClientHttpServiceGroupConfigurer;
import org.springframework.web.service.registry.ImportHttpServices;

/**
 * Registers the SupportHub API client and teaches its HTTP service group to fetch,
 * cache and send OAuth 2 access tokens.
 */
@Configuration
@ImportHttpServices(group = "supporthub", types = SupportHubTickets.class)
public class ApiClientConfig {

    /** Obtains tokens outside of any web request (a batch job has no logged-in user). */
    @Bean
    OAuth2AuthorizedClientManager authorizedClientManager(
            ClientRegistrationRepository registrations,
            OAuth2AuthorizedClientService authorizedClients) {
        return new AuthorizedClientServiceOAuth2AuthorizedClientManager(
                registrations, authorizedClients);
    }

    /** Adds the token interceptor to every client in every HTTP service group. */
    @Bean
    OAuth2RestClientHttpServiceGroupConfigurer oauth2Clients(
            OAuth2AuthorizedClientManager manager) {
        return OAuth2RestClientHttpServiceGroupConfigurer.from(manager);
    }
}
