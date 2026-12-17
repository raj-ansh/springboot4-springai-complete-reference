package com.supporthub.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.resilience.annotation.ConcurrencyLimit;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

/**
 * Looks up a customer's support tier. The directory is helpful but not essential:
 * if it is down, SupportHub keeps working and treats the customer as STANDARD.
 */
@Service
public class CustomerTierService {

    private static final Logger log = LoggerFactory.getLogger(CustomerTierService.class);

    private final DirectoryLookup lookup;

    public CustomerTierService(DirectoryLookup lookup) {
        this.lookup = lookup;
    }

    public CustomerProfile.Tier tierOf(String email) {
        try {
            return lookup.find(email).tier();
        } catch (HttpClientErrorException.NotFound e) {
            return CustomerProfile.Tier.STANDARD;
        } catch (RestClientException e) {
            log.warn("Customer directory unavailable, defaulting tier for {}: {}",
                    email, e.getMessage());
            return CustomerProfile.Tier.STANDARD;
        }
    }

    /**
     * A separate bean so that the {@code @Retryable} proxy is applied. Calling a
     * proxied method from inside the same class would bypass the proxy.
     */
    @Service
    public static class DirectoryLookup {

        private final CustomerDirectoryClient client;

        public DirectoryLookup(CustomerDirectoryClient client) {
            this.client = client;
        }

        /** Retries transient failures (not 4xx answers), at most 10 concurrent calls. */
        @Retryable(includes = RestClientException.class,
                excludes = HttpClientErrorException.class,
                maxRetries = 2, delay = 200, multiplier = 2)
        @ConcurrencyLimit(10)
        public CustomerProfile find(String email) {
            return client.findByEmail(email);
        }
    }
}
