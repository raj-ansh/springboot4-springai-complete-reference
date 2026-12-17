package com.supporthub.client;

import org.springframework.context.annotation.Configuration;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.web.service.registry.ImportHttpServices;

/**
 * Registers {@link CustomerDirectoryClient} in the "directory" HTTP service group.
 * Spring Boot configures the group from {@code spring.http.serviceclient.directory.*}
 * properties (base URL, timeouts), so no RestClient plumbing is needed here.
 * {@code @EnableResilientMethods} activates {@code @Retryable} and {@code @ConcurrencyLimit}.
 */
@Configuration
@EnableResilientMethods
@ImportHttpServices(group = "directory", types = CustomerDirectoryClient.class)
public class ClientConfig {
}
