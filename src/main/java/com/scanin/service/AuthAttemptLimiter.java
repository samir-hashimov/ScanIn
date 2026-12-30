package com.scanin.service;

import com.scanin.exception.TooManyAuthAttemptsException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class AuthAttemptLimiter {
    private static final int MAX_FAILURES = 10;
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private final ConcurrentHashMap<String, AttemptWindow> attempts = new ConcurrentHashMap<>();

    public void checkAllowed(String key) {
        AttemptWindow window = attempts.get(key);
        if (window != null && window.blockedUntil != null && window.blockedUntil.isAfter(Instant.now())) {
            throw new TooManyAuthAttemptsException();
        }
    }

    public void recordFailure(String key) {
        Instant now = Instant.now();
        attempts.compute(key, (ignored, current) -> {
            AttemptWindow window = current == null || current.startedAt.plus(WINDOW).isBefore(now)
                    ? new AttemptWindow(now, 0, null) : current;
            int failures = window.failures + 1;
            return new AttemptWindow(window.startedAt, failures,
                    failures >= MAX_FAILURES ? now.plus(WINDOW) : null);
        });
        if (attempts.size() > 10_000) {
            attempts.entrySet().removeIf(entry -> entry.getValue().startedAt.plus(WINDOW).isBefore(now));
        }
    }

    public void recordSuccess(String key) {
        attempts.remove(key);
    }

    private record AttemptWindow(Instant startedAt, int failures, Instant blockedUntil) { }
}
