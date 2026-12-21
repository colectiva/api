package com.colectiva.api.services.security.impl;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limita los intentos de login fallidos por clave (email + IP), en memoria.
 * Con {@value #MAX_FAILURES} fallos dentro de la ventana, la clave queda bloqueada
 * hasta que el fallo más viejo de esa ventana salga de ella.
 */
@Component
public class LoginAttemptLimiter {
    public static final int MAX_FAILURES = 5;
    public static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int CLEANUP_THRESHOLD = 10_000;

    private final Clock clock;
    private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();

    public LoginAttemptLimiter() {
        this(Clock.systemUTC());
    }

    LoginAttemptLimiter(Clock clock) {
        this.clock = clock;
    }

    public static String key(String email, String ip) {
        return (email == null ? "" : email.trim().toLowerCase()) + "|" + (ip == null ? "" : ip);
    }

    /** Tiempo que falta para poder volver a intentar, o vacío si la clave no está bloqueada. */
    public Optional<Duration> blockedFor(String key) {
        Deque<Instant> attempts = failures.get(key);
        if (attempts == null) return Optional.empty();
        synchronized (attempts) {
            Instant now = clock.instant();
            prune(attempts, now);
            if (attempts.size() < MAX_FAILURES) return Optional.empty();
            Instant oldestRelevant = attempts.stream()
                    .skip(attempts.size() - MAX_FAILURES).findFirst().orElseThrow();
            return Optional.of(Duration.between(now, oldestRelevant.plus(WINDOW)));
        }
    }

    public void recordFailure(String key) {
        if (failures.size() > CLEANUP_THRESHOLD) cleanup();
        Deque<Instant> attempts = failures.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (attempts) {
            Instant now = clock.instant();
            prune(attempts, now);
            attempts.addLast(now);
            while (attempts.size() > MAX_FAILURES) attempts.removeFirst();
        }
    }

    public void reset(String key) {
        failures.remove(key);
    }

    private void prune(Deque<Instant> attempts, Instant now) {
        Instant limit = now.minus(WINDOW);
        while (!attempts.isEmpty() && !attempts.peekFirst().isAfter(limit)) attempts.removeFirst();
    }

    private void cleanup() {
        Instant now = clock.instant();
        failures.entrySet().removeIf(entry -> {
            synchronized (entry.getValue()) {
                prune(entry.getValue(), now);
                return entry.getValue().isEmpty();
            }
        });
    }
}
