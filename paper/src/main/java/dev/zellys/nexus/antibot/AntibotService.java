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
package dev.zellys.nexus.antibot;

import dev.zellys.nexus.common.store.YamlStore;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class AntibotService {
    static final long WINDOW_SECONDS = 10;
    static final int MAX_JOINS_PER_WINDOW = 4;
    static final Pattern NAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{3,16}$");

    public enum Verdict {
        ALLOW,
        BAD_NAME,
        THROTTLED,
        BLACKLISTED,
        PANIC
    }

    private final YamlStore store;
    private volatile long windowSeconds;
    private volatile int maxJoinsPerWindow;
    private volatile boolean attackModeAutoEnable = true;
    private volatile int attackModeThreshold = 8;
    private volatile int attackModeDurationSeconds = 60;
    private volatile boolean requirePingBeforeConnect = false;
    private volatile boolean alertStaffOnAttack = true;
    private final Map<String, Deque<Long>> joins = new HashMap<>();
    private final Map<String, Long> recentPings = new HashMap<>();
    private final Deque<Long> globalJoins = new ArrayDeque<>();
    private final Set<String> blacklist = new HashSet<>();
    private volatile boolean panicMode = false;
    private volatile long panicUntilMs = 0L;

    public AntibotService(YamlStore store) {
        this(store, WINDOW_SECONDS, MAX_JOINS_PER_WINDOW);
    }

    @SuppressWarnings("unchecked")
    public AntibotService(YamlStore store, long windowSeconds, int maxJoinsPerWindow) {
        this.store = store;
        this.windowSeconds = windowSeconds;
        this.maxJoinsPerWindow = maxJoinsPerWindow;
        Object root = store.load().get("ips");
        if (root instanceof List) {
            for (Object entry : (List<?>) root) {
                if (entry instanceof String) {
                    blacklist.add((String) entry);
                }
            }
        }
    }

    public synchronized Verdict check(String name, String ip) {
        long nowMs = System.currentTimeMillis();
        if (panicMode && panicUntilMs > 0L && nowMs > panicUntilMs) {
            panicMode = false;
            panicUntilMs = 0L;
        }
        while (!globalJoins.isEmpty() && globalJoins.peekFirst() < nowMs - 1000) {
            globalJoins.pollFirst();
        }
        globalJoins.addLast(nowMs);

        if (attackModeAutoEnable && globalJoins.size() >= attackModeThreshold) {
            panicMode = true;
            panicUntilMs = nowMs + (attackModeDurationSeconds * 1000L);
        }

        if (panicMode) {
            return Verdict.PANIC;
        }

        if (name == null || !NAME_PATTERN.matcher(name).matches()) {
            return Verdict.BAD_NAME;
        }
        if (blacklist.contains(ip)) {
            return Verdict.BLACKLISTED;
        }
        recentPings.entrySet().removeIf(e -> e.getValue() < nowMs - 60_000L);
        if (requirePingBeforeConnect && !recentPings.containsKey(ip)) {
            return Verdict.THROTTLED;
        }
        long now = Instant.now().getEpochSecond();
        long cutoff = now - windowSeconds;
        joins.entrySet().removeIf(entry -> {
            Deque<Long> deque = entry.getValue();
            while (!deque.isEmpty() && deque.peekFirst() < cutoff) {
                deque.pollFirst();
            }
            return deque.isEmpty();
        });
        Deque<Long> times = joins.computeIfAbsent(ip, key -> new ArrayDeque<>());
        times.addLast(now);
        if (times.size() > maxJoinsPerWindow) {
            return Verdict.THROTTLED;
        }
        return Verdict.ALLOW;
    }

    public synchronized boolean block(String ip) {
        boolean added = blacklist.add(ip);
        if (added) {
            persist();
        }
        return added;
    }

    public synchronized boolean unblock(String ip) {
        boolean removed = blacklist.remove(ip);
        if (removed) {
            persist();
        }
        return removed;
    }

    public synchronized Set<String> blocked() {
        return Set.copyOf(blacklist);
    }

    public synchronized int blockedCount() {
        return blacklist.size();
    }

    public synchronized int connectionRate() {
        long nowMs = System.currentTimeMillis();
        while (!globalJoins.isEmpty() && globalJoins.peekFirst() < nowMs - 1000) {
            globalJoins.pollFirst();
        }
        return globalJoins.size();
    }

    public boolean isPanic() {
        return panicMode;
    }

    public void setPanic(boolean panic) {
        this.panicMode = panic;
        this.panicUntilMs = 0L;
    }

    public synchronized void recordPing(String ip) {
        if (ip != null && !ip.isEmpty()) {
            recentPings.put(ip, System.currentTimeMillis());
        }
    }

    public boolean requirePingBeforeConnect() {
        return requirePingBeforeConnect;
    }

    public boolean alertStaffOnAttack() {
        return alertStaffOnAttack;
    }

    public void update(dev.zellys.nexus.config.NexusConfig.AntibotSettings updated) {
        if (updated != null) {
            this.windowSeconds = updated.windowSeconds();
            this.maxJoinsPerWindow = updated.maxJoinsPerWindow();
            this.attackModeAutoEnable = updated.attackModeAutoEnable();
            this.attackModeThreshold = updated.attackModeThreshold();
            this.attackModeDurationSeconds = updated.attackModeDurationSeconds();
            this.requirePingBeforeConnect = updated.requirePingBeforeConnect();
            this.alertStaffOnAttack = updated.alertStaffOnAttack();
        }
    }

    private void persist() {
        Map<String, Object> data = new HashMap<>();
        data.put("ips", List.copyOf(blacklist));
        store.save(data);
    }
}
