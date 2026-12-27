package com.example.mini_ecommerce.auth.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginAttemptService {

    private final int maxAttempts;
    private final Duration lockDuration;
    private final Clock clock;
    private final ConcurrentHashMap<String, AttemptRecord> attempts = new ConcurrentHashMap<>();

    public LoginAttemptService(
            @Value("${app.login.max-attempts:5}") int maxAttempts,
            @Value("${app.login.lock-minutes:15}") long lockMinutes,
            Clock clock
    ) {
        this.maxAttempts = maxAttempts;
        this.lockDuration = Duration.ofMinutes(lockMinutes);
        this.clock = clock;
    }

    public boolean isBlocked(String email, String ip) {
        String key = buildKey(email, ip);
        AttemptRecord record = attempts.get(key);
        if (record == null) {
            return false;
        }
        Instant now = Instant.now(clock);
        if (now.isAfter(record.windowEnd())) {
            attempts.remove(key);
            return false;
        }
        return record.count() >= maxAttempts;
    }

    public void recordFailure(String email, String ip) {
        String key = buildKey(email, ip);
        Instant now = Instant.now(clock);
        attempts.compute(key, (k, existing) -> {
            if (existing == null || now.isAfter(existing.windowEnd())) {
                return new AttemptRecord(1, now.plus(lockDuration));
            }
            return new AttemptRecord(existing.count() + 1, existing.windowEnd());
        });
    }

    public void recordSuccess(String email, String ip) {
        attempts.remove(buildKey(email, ip));
    }

    private String buildKey(String email, String ip) {
        return email.trim().toLowerCase() + "|" + (ip != null ? ip : "unknown");
    }

    private record AttemptRecord(int count, Instant windowEnd) {
    }
}
