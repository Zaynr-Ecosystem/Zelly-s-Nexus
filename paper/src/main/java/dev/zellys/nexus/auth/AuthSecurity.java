/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.auth;

import java.time.Instant;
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

    private record AttemptRecord(int count, long lockExpiry) {
    }

    private final int minPasswordLength;
    private final int maxPasswordLength;
    private final int maxFailedAttempts;
    private final long lockoutSeconds;
    private final Map<String, AttemptRecord> attempts = new ConcurrentHashMap<>();

    public AuthSecurity() {
        this(MIN_PASSWORD_LENGTH, MAX_PASSWORD_LENGTH, MAX_FAILED_ATTEMPTS, LOCKOUT_SECONDS);
    }

    public AuthSecurity(int minPasswordLength, int maxPasswordLength, int maxFailedAttempts, long lockoutSeconds) {
        this.minPasswordLength = minPasswordLength;
        this.maxPasswordLength = maxPasswordLength;
        this.maxFailedAttempts = maxFailedAttempts;
        this.lockoutSeconds = lockoutSeconds;
    }

    public int maxPasswordLength() {
        return maxPasswordLength;
    }

    public LockStatus checkLock(UUID uuid, String ip) {
        long now = Instant.now().getEpochSecond();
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
        long now = Instant.now().getEpochSecond();
        recordFailureFor(uuid.toString(), now);
        if (ip != null && !ip.isBlank()) {
            recordFailureFor(ip, now);
        }
    }

    private void recordFailureFor(String key, long now) {
        attempts.compute(key, (k, existing) -> {
            if (existing == null || existing.lockExpiry <= now) {
                int count = (existing != null && existing.lockExpiry <= now && existing.count >= maxFailedAttempts)
                        ? 1 : (existing != null ? existing.count + 1 : 1);
                long lock = count >= maxFailedAttempts ? now + lockoutSeconds : 0;
                return new AttemptRecord(count, lock);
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
