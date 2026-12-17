package com.supporthub.first;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalTime;
import java.util.List;

/**
 * A tiny service bean: it knows the support team's opening hours and today's FAQ topics.
 * Chapter 3 explains how Spring creates it and hands it to the controllers.
 */
@Service
public class SupportDesk {

    private static final LocalTime OPENS = LocalTime.of(8, 0);
    private static final LocalTime CLOSES = LocalTime.of(20, 0);

    private final Clock clock;

    public SupportDesk(Clock clock) {
        this.clock = clock;
    }

    public boolean isOpenNow() {
        LocalTime now = LocalTime.now(clock);
        return !now.isBefore(OPENS) && now.isBefore(CLOSES);
    }

    public String openingHours() {
        return OPENS + "–" + CLOSES;
    }

    public List<String> popularTopics() {
        return List.of("Resetting your password",
                       "Downloading invoices",
                       "Setting up single sign-on");
    }
}
