package com.colectiva.api.services.security.impl;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class LoginAttemptLimiterTest {
    private static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @Test
    void blocksAfterFiveFailuresUntilWindowPassesAndSuccessResets() {
        MutableClock clock = new MutableClock();
        LoginAttemptLimiter limiter = new LoginAttemptLimiter(clock);
        String key = LoginAttemptLimiter.key("User@Example.test ", "10.0.0.1");
        assertEquals(LoginAttemptLimiter.key("user@example.test", "10.0.0.1"), key);

        for (int i = 0; i < 4; i++) {
            limiter.recordFailure(key);
            clock.now = clock.now.plusSeconds(60);
        }
        assertTrue(limiter.blockedFor(key).isEmpty());
        limiter.recordFailure(key);
        assertTrue(limiter.blockedFor(key).isPresent());
        assertTrue(limiter.blockedFor(LoginAttemptLimiter.key("user@example.test", "10.0.0.2")).isEmpty());

        // El primer fallo fue hace 4 min: sale de la ventana a los 15 min.
        assertEquals(Duration.ofMinutes(11), limiter.blockedFor(key).orElseThrow());
        clock.now = clock.now.plus(Duration.ofMinutes(11));
        assertTrue(limiter.blockedFor(key).isEmpty());

        limiter.recordFailure(key);
        assertTrue(limiter.blockedFor(key).isPresent());
        limiter.reset(key);
        assertTrue(limiter.blockedFor(key).isEmpty());
    }
}
