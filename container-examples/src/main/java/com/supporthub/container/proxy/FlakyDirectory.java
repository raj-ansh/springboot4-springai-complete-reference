package com.supporthub.container.proxy;

import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Simulates a remote directory that fails twice before answering. The container wraps this
 * bean in a proxy that retries lookup(); the proxy only sees calls that come from outside.
 */
@Service
public class FlakyDirectory {

    private final AtomicInteger attempts = new AtomicInteger();
    private volatile int failuresBeforeSuccess = 2;

    @Retryable(maxRetries = 3, delay = 10)
    public String lookup(String email) {
        if (attempts.incrementAndGet() <= failuresBeforeSuccess) {
            throw new IllegalStateException("directory unavailable");
        }
        return email + " is a GOLD customer";
    }

    /** Self-invocation: "this.lookup(...)" bypasses the proxy, so there is no retry. */
    public String lookupForReport(String email) {
        return "Report: " + lookup(email);
    }

    public int attempts() {
        return attempts.get();
    }

    public void reset(int failures) {
        attempts.set(0);
        failuresBeforeSuccess = failures;
    }
}
