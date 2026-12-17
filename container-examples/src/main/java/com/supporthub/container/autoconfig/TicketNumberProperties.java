package com.supporthub.container.autoconfig;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings under "supporthub.ticket-number". Defaults apply when a property is absent.
 *
 * @param enabled whether the formatter is auto-configured
 * @param prefix  text placed before the number
 * @param digits  minimum number of digits, padded with zeros
 */
@ConfigurationProperties("supporthub.ticket-number")
public record TicketNumberProperties(@DefaultValue("true") boolean enabled,
                                     @DefaultValue("SH") String prefix,
                                     @DefaultValue("6") int digits) {
}
