package com.supporthub.first;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

/** A plain unit test: no Spring at all, because SupportDesk is an ordinary Java object. */
class SupportDeskTest {

    private static SupportDesk deskAt(String isoInstant) {
        return new SupportDesk(Clock.fixed(Instant.parse(isoInstant), ZoneOffset.UTC));
    }

    @Test
    void isOpenDuringBusinessHours() {
        assertThat(deskAt("2026-12-14T09:30:00Z").isOpenNow()).isTrue();
    }

    @Test
    void isClosedAtTheClosingTimeAndOvernight() {
        assertThat(deskAt("2026-12-14T20:00:00Z").isOpenNow()).isFalse();
        assertThat(deskAt("2026-12-14T03:00:00Z").isOpenNow()).isFalse();
    }
}
