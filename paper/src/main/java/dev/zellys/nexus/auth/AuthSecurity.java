/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY. See the LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.auth;

import java.time.Clock;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AuthSecurity {
    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final long LOCKOUT_SECONDS = 60L;
    public static final int MIN_PASSWORD_LENGTH = 4;
    public static final int MAX_PASSWORD_LENGTH = 64;
    private static final Set<String> COMMON_PASSWORDS = Set.of(
            "1234", "12345", "123456", "12345678", "password", "qwerty", "minecraft", "admin"
    );

    public record LockStatus(boolean locked, long remainingSeconds) {
    }

    public enum PasswordStrength {
        OK,
        TOO_SHORT,
        TOO_LONG,
        MATCHES_USERNAME,
        COMMON_PASSWORD
    }

    private record AttemptRecord(int count, long lockExpiry, long lastAttemptEpoch) {
    }

    private volatile int minPasswordLength;
    private volatile int maxPasswordLength;
    private volatile int maxFailedAttempts;
    private volatile long lockoutSeconds;
    private final Clock clock;
    private final Map<String, AttemptRecord> attempts = new ConcurrentHashMap<>();

    public AuthSecurity() {
        this(MIN_PASSWORD_LENGTH, MAX_PASSWORD_LENGTH, MAX_FAILED_ATTEMPTS, LOCKOUT_SECONDS, Clock.systemUTC());
    }

    public AuthSecurity(int minPasswordLength, int maxPasswordLength, int maxFailedAttempts, long lockoutSeconds) {
        this(minPasswordLength, maxPasswordLength, maxFailedAttempts, lockoutSeconds, Clock.systemUTC());
    }

    public AuthSecurity(int minPasswordLength, int maxPasswordLength, int maxFailedAttempts, long lockoutSeconds, Clock clock) {
        this.minPasswordLength = minPasswordLength;
        this.maxPasswordLength = maxPasswordLength;
        this.maxFailedAttempts = maxFailedAttempts;
        this.lockoutSeconds = lockoutSeconds;
        this.clock = clock != null ? clock : Clock.systemUTC();
    }

    public void updateBounds(int minPasswordLength, int maxPasswordLength, int maxFailedAttempts, long lockoutSeconds) {
        int clampedMin = Math.min(72, Math.max(1, minPasswordLength));
        int clampedMax = Math.min(72, Math.max(clampedMin, maxPasswordLength));
        this.minPasswordLength = clampedMin;
        this.maxPasswordLength = clampedMax;
        this.maxFailedAttempts = Math.max(1, maxFailedAttempts);
        this.lockoutSeconds = Math.max(1L, lockoutSeconds);
        pruneExpired(clock.instant().getEpochSecond());
    }

    public int minPasswordLength() {
        return minPasswordLength;
    }

    public int maxPasswordLength() {
        return maxPasswordLength;
    }

    public int trackedCount() {
        return attempts.size();
    }

    public int purgeExpired() {
        return pruneExpired(clock.instant().getEpochSecond());
    }

    public LockStatus checkLock(UUID uuid, String ip) {
        long now = clock.instant().getEpochSecond();
        pruneExpired(now);
        String key = uuid.toString();
        AttemptRecord record = attempts.get(key);
        if (record != null && record.lockExpiry > now) {
            return new LockStatus(true, record.lockExpiry - now);
        }
        if (ip != null && !ip.isBlank()) {
            AttemptRecord ipRecord = attempts.get(ip);
            if (ipRecord != null && ipRecord.lockExpiry > now) {
                return new LockStatus(true, ipRecord.lockExpiry - now);
            }
        }
        return new LockStatus(false, 0);
    }

    public void recordFailure(UUID uuid, String ip) {
        long now = clock.instant().getEpochSecond();
        pruneExpired(now);
        recordFailureFor(uuid.toString(), now);
        if (ip != null && !ip.isBlank()) {
            recordFailureFor(ip, now);
        }
    }

    private int pruneExpired(long now) {
        long window = this.lockoutSeconds;
        int before = attempts.size();
        attempts.entrySet().removeIf(entry -> {
            AttemptRecord rec = entry.getValue();
            if (rec.lockExpiry > 0) {
                return rec.lockExpiry <= now;
            }
            return now - rec.lastAttemptEpoch >= window;
        });
        return Math.max(0, before - attempts.size());
    }

    private void recordFailureFor(String key, long now) {
        int limit = this.maxFailedAttempts;
        long duration = this.lockoutSeconds;
        attempts.compute(key, (k, existing) -> {
            if (existing == null || existing.lockExpiry <= now) {
                int count = (existing != null && existing.lockExpiry <= now && existing.count >= limit)
                        ? 1 : (existing != null ? existing.count + 1 : 1);
                long lock = count >= limit ? now + duration : 0;
                return new AttemptRecord(count, lock, now);
            } else {
                return existing;
            }
        });
    }

    public void reset(UUID uuid, String ip) {
        attempts.remove(uuid.toString());
        if (ip != null && !ip.isBlank()) {
            attempts.remove(ip);
        }
    }

    public PasswordStrength validatePassword(String username, String password) {
        if (password == null || password.length() < minPasswordLength) {
            return PasswordStrength.TOO_SHORT;
        }
        if (password.length() > maxPasswordLength) {
            return PasswordStrength.TOO_LONG;
        }
        if (username != null && password.equalsIgnoreCase(username)) {
            return PasswordStrength.MATCHES_USERNAME;
        }
        if (COMMON_PASSWORDS.contains(password.toLowerCase())) {
            return PasswordStrength.COMMON_PASSWORD;
        }
        return PasswordStrength.OK;
    }
}
