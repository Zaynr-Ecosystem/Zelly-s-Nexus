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
package dev.zellys.nexus.trades;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * Pending requests (one per receiver) and running trades (one per player). Not thread safe:
 * {@link TradeService} is the only caller and synchronizes.
 */
public final class TradeBook<I> {
    public record Request(UUID from, UUID to, long expiresAt) {
    }

    public enum Sent { OK, SELF, BUSY, COOLDOWN }

    private final Map<UUID, Request> requests = new HashMap<>();
    private final Map<UUID, TradeSession<I>> sessions = new HashMap<>();
    private final Map<UUID, Long> lastRequest = new HashMap<>();

    public Sent request(UUID from, UUID to, long now, long cooldownMillis, long ttlMillis) {
        if (from.equals(to)) {
            return Sent.SELF;
        }
        if (sessions.containsKey(from) || sessions.containsKey(to) || pending(to, now) != null) {
            return Sent.BUSY;
        }
        if (cooldownLeft(from, now, cooldownMillis) > 0) {
            return Sent.COOLDOWN;
        }
        requests.put(to, new Request(from, to, now + ttlMillis));
        lastRequest.put(from, now);
        return Sent.OK;
    }

    public long cooldownLeft(UUID from, long now, long cooldownMillis) {
        Long last = lastRequest.get(from);
        return last == null ? 0L : Math.max(0L, last + cooldownMillis - now);
    }

    public @Nullable Request pending(UUID to, long now) {
        Request request = requests.get(to);
        return request != null && request.expiresAt() > now ? request : null;
    }

    public @Nullable TradeSession<I> accept(UUID to, long now) {
        Request request = pending(to, now);
        if (request == null || sessions.containsKey(to) || sessions.containsKey(request.from())) {
            return null;
        }
        requests.remove(to);
        requests.remove(request.from());
        TradeSession<I> session = new TradeSession<>(request.from(), to, now);
        sessions.put(request.from(), session);
        sessions.put(to, session);
        return session;
    }

    public @Nullable Request deny(UUID to, long now) {
        Request request = pending(to, now);
        if (request != null) {
            requests.remove(to);
        }
        return request;
    }

    public @Nullable TradeSession<I> session(UUID player) {
        return sessions.get(player);
    }

    public Set<TradeSession<I>> sessions() {
        return new LinkedHashSet<>(sessions.values());
    }

    /** Ends the player's trade for both sides and returns it. */
    public @Nullable TradeSession<I> end(UUID player) {
        TradeSession<I> session = sessions.remove(player);
        if (session != null) {
            sessions.remove(session.partner(player));
        }
        return session;
    }

    /** Logout: ends the trade and drops the requests the player sent or received. */
    public @Nullable TradeSession<I> leave(UUID player) {
        requests.values().removeIf(r -> r.from().equals(player) || r.to().equals(player));
        return end(player);
    }

    /** Removes and returns the requests that ran out of time. */
    public List<Request> expire(long now) {
        List<Request> expired = new ArrayList<>();
        requests.values().removeIf(r -> r.expiresAt() <= now && expired.add(r));
        return expired;
    }
}
