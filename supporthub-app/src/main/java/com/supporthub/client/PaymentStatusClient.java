package com.supporthub.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.Optional;

/**
 * Reads the payment provider's public status page with the fluent {@link RestClient} API,
 * so agents can see at a glance whether billing tickets may be caused by an outage.
 */
@Component
public class PaymentStatusClient {

    private final RestClient rest;

    public PaymentStatusClient(RestClient.Builder builder,
            @Value("${supporthub.payment-status-url:https://status.payments.example}")
            String baseUrl) {
        this.rest = builder.baseUrl(baseUrl).build();
    }

    /** Returns the provider's status, or empty when the status page itself is unavailable. */
    public Optional<ProviderStatus> currentStatus() {
        try {
            ProviderStatus status = rest.get()
                    .uri("/api/v2/status")
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new StatusPageUnavailableException(response.getStatusCode());
                    })
                    .body(ProviderStatus.class);
            return Optional.ofNullable(status);
        } catch (StatusPageUnavailableException | ResourceAccessException e) {
            return Optional.empty();
        }
    }

    public record ProviderStatus(String indicator, String description, Instant updatedAt) {

        public boolean operational() {
            return "none".equals(indicator);
        }
    }

    static class StatusPageUnavailableException extends RuntimeException {
        StatusPageUnavailableException(HttpStatusCode status) {
            super("Status page answered " + status);
        }
    }
}
