package com.supporthub.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.time.Duration;

/**
 * Type-safe settings under the {@code supporthub.*} prefix.
 * Records give immutable, constructor-bound configuration; {@code @Validated}
 * makes the application fail fast at startup if a value is out of range.
 *
 * @param pageSize                number of tickets shown per page
 * @param backlogWarningThreshold active tickets above which the health check reports a warning
 * @param urgentResponseTarget    how quickly an URGENT ticket should receive a first response
 * @param directory               settings for the external customer directory service
 * @param security                security secrets and settings
 */
@Validated
@ConfigurationProperties("supporthub")
public record SupportHubProperties(
        @DefaultValue("20") @Min(5) @Max(100) int pageSize,
        @DefaultValue("50") @Min(1) int backlogWarningThreshold,
        @DefaultValue("PT4H") @NotNull Duration urgentResponseTarget,
        @Valid @DefaultValue Directory directory,
        @Valid @DefaultValue Security security) {

    /**
     * @param baseUrl root URL of the customer directory API
     * @param timeout read timeout for directory calls
     */
    public record Directory(
            @DefaultValue("http://localhost:8089") @NotNull URI baseUrl,
            @DefaultValue("2s") @NotNull Duration timeout) {
    }

    /**
     * @param rememberMeKey secret that signs remember-me cookies; every instance of the
     *                      application must use the same value
     */
    public record Security(@NotBlank @Size(min = 32) String rememberMeKey) {
    }
}
