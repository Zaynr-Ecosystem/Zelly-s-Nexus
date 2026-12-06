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

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * State of one trade. Offers only point at inventory slots: nothing leaves an inventory before
 * {@link TradeSwap}, so cancelling, logging out or crashing cannot lose an item.
 *
 * <p>Every offer change bumps {@link #revision()} and clears both players' marks; Ready and Confirm
 * carry the revision the player was shown, so an offer cannot be swapped under their cursor.
 */
public final class TradeSession<I> {
    public enum Cancel { PLAYER, QUIT, DAMAGE, TELEPORT, DISTANCE, WORLD, TIMEOUT, DISABLED }

    public enum Confirm { STALE, NOT_READY, WAIT, PENDING, EXECUTE }

    public static final class Side<I> {
        private final UUID id;
        private final Map<Integer, I> items = new LinkedHashMap<>();
        private BigDecimal money = BigDecimal.ZERO;
        private boolean ready;
        private boolean confirmed;

        private Side(UUID id) {
            this.id = id;
        }

        public UUID id() {
            return id;
        }

        /** Offered stacks by inventory slot: a copy of the stack with the offered amount. */
        public Map<Integer, I> items() {
            return Collections.unmodifiableMap(items);
        }

        public BigDecimal money() {
            return money;
        }

        public boolean ready() {
            return ready;
        }

        public boolean confirmed() {
            return confirmed;
        }
    }

    private final Side<I> first;
    private final Side<I> second;
    private final long startedAt;
    private int revision;
    private long readyAt;

    public TradeSession(UUID first, UUID second, long now) {
        this.first = new Side<>(first);
        this.second = new Side<>(second);
        this.startedAt = now;
    }

    public Side<I> side(UUID player) {
        if (first.id.equals(player)) {
            return first;
        }
        if (second.id.equals(player)) {
            return second;
        }
        throw new IllegalArgumentException("not part of this trade: " + player);
    }

    public Side<I> first() {
        return first;
    }

    public Side<I> second() {
        return second;
    }

    public UUID partner(UUID player) {
        return side(player) == first ? second.id : first.id;
    }

    public int revision() {
        return revision;
    }

    public long startedAt() {
        return startedAt;
    }

    /** Offers the stack of a slot; {@code null} takes it out of the offer. */
    public void offer(UUID player, int slot, I item) {
        Side<I> side = side(player);
        I previous = item == null ? side.items.remove(slot) : side.items.put(slot, item);
        if (item != null || previous != null) {
            changed();
        }
    }

    public void clear(UUID player) {
        Side<I> side = side(player);
        if (!side.items.isEmpty() || side.money.signum() != 0) {
            side.items.clear();
            side.money = BigDecimal.ZERO;
            changed();
        }
    }

    public void money(UUID player, BigDecimal amount) {
        Side<I> side = side(player);
        if (side.money.compareTo(amount) != 0) {
            side.money = amount;
            changed();
        }
    }

    /** False when the player acted on an outdated screen. */
    public boolean ready(UUID player, int seen, boolean ready, long now) {
        if (seen != revision) {
            return false;
        }
        boolean before = bothReady();
        side(player).ready = ready;
        if (!ready) {
            first.confirmed = false;
            second.confirmed = false;
        } else if (!before && bothReady()) {
            readyAt = now;
        }
        return true;
    }

    public boolean bothReady() {
        return first.ready && second.ready;
    }

    /** Milliseconds until Confirm unlocks (meaningful while both are ready). */
    public long waitMillis(long now, long delayMillis) {
        return Math.max(0L, readyAt + delayMillis - now);
    }

    public Confirm confirm(UUID player, int seen, long now, long delayMillis) {
        if (seen != revision) {
            return Confirm.STALE;
        }
        if (!bothReady()) {
            return Confirm.NOT_READY;
        }
        if (waitMillis(now, delayMillis) > 0) {
            return Confirm.WAIT;
        }
        side(player).confirmed = true;
        return first.confirmed && second.confirmed ? Confirm.EXECUTE : Confirm.PENDING;
    }

    /** After a refused swap: the offers stay, both players have to agree again. */
    public void reopen() {
        changed();
    }

    private void changed() {
        revision++;
        first.ready = false;
        second.ready = false;
        first.confirmed = false;
        second.confirmed = false;
    }
}
