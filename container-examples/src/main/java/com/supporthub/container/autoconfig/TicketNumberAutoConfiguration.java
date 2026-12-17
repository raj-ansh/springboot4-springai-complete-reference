package com.supporthub.container.autoconfig;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * A miniature auto-configuration, built exactly like Spring Boot's own: it is listed in
 * META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports,
 * guarded by conditions, and it backs off when the application defines its own bean.
 */
@AutoConfiguration
@ConditionalOnBooleanProperty(name = "supporthub.ticket-number.enabled",
                              matchIfMissing = true)
@EnableConfigurationProperties(TicketNumberProperties.class)
public class TicketNumberAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    TicketNumberFormatter ticketNumberFormatter(TicketNumberProperties properties) {
        String pattern = "%s-%0" + properties.digits() + "d";
        return id -> pattern.formatted(properties.prefix(), id);
    }
}
