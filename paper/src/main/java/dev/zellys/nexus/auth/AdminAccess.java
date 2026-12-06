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

import at.favre.lib.crypto.bcrypt.BCrypt;
import dev.zellys.nexus.common.store.YamlStore;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class AdminAccess {
    public enum Result {
        GRANTED,
        DENIED,
        LOCKED,
        NOT_SET,
        TOO_SHORT,
        ALREADY_SET
    }

    private record Failures(int count, long lockedUntil) {
    }

    private static final String HASH_KEY = "code_hash";

    private final YamlStore store;
    private final Clock clock;
    private final Map<String, Failures> failures = new ConcurrentHashMap<>();
    private volatile int minLength = 6;
    private volatile int maxAttempts = 3;
    private volatile long lockoutSeconds = 300L;

    public AdminAccess(YamlStore store, Clock clock) {
        this.store = store;
        this.clock = clock != null ? clock : Clock.systemUTC();
    }

    public void update(int minLength, int maxAttempts, long lockoutSeconds) {
        this.minLength = Math.max(4, minLength);
        this.maxAttempts = Math.max(1, maxAttempts);
        this.lockoutSeconds = Math.max(1L, lockoutSeconds);
    }

    public synchronized boolean configured() {
        return store.load().get(HASH_KEY) instanceof String;
    }

    public synchronized Result setCode(String code) {
        if (configured()) {
            return Result.ALREADY_SET;
        }
        return write(code);
    }

    public synchronized Result changeCode(String actor, String oldCode, String newCode) {
        Result check = verify(actor, oldCode);
        if (check != Result.GRANTED) {
            return check;
        }
        return write(newCode);
    }

    public synchronized Result verify(String actor, String code) {
        if (!(store.load().get(HASH_KEY) instanceof String hash)) {
            return Result.NOT_SET;
        }
        long now = clock.instant().getEpochSecond();
        Failures current = failures.get(actor);
        if (current != null && current.lockedUntil() > now) {
            return Result.LOCKED;
        }
        if (code != null && BCrypt.verifyer().verify(code.toCharArray(), hash.toCharArray()).verified) {
            failures.remove(actor);
            return Result.GRANTED;
        }
        boolean expired = current != null && current.lockedUntil() > 0 && current.lockedUntil() <= now;
        int count = (current == null || expired ? 0 : current.count()) + 1;
        failures.put(actor, new Failures(count, count >= maxAttempts ? now + lockoutSeconds : 0L));
        return count >= maxAttempts ? Result.LOCKED : Result.DENIED;
    }

    private Result write(String code) {
        if (code == null || code.length() < minLength) {
            return Result.TOO_SHORT;
        }
        Map<String, Object> data = new HashMap<>();
        data.put(HASH_KEY, BCrypt.withDefaults().hashToString(12, code.toCharArray()));
        store.save(data);
        return Result.GRANTED;
    }
}
