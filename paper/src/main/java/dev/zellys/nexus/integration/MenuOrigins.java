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
package dev.zellys.nexus.integration;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Where a menu chain came from ({@code hk_hub} = mod K screen, {@code zn},
 * {@code zg}). A mark waits {@code menus.origin-ttl-seconds} for the next dialog, which adopts it;
 * Back or Close on a top-level screen then returns to the origin. Guard calls this by reflection.
 */
public final class MenuOrigins {
    public static final String HK_HUB = "hk_hub";
    /** an adopted origin expires after this idle time instead of tracking dialog closes. */
    private static final long ACTIVE_IDLE_MS = 120_000L;
    private static volatile long pendingTtlMs = 10_000L;

    private record Mark(String origin, long at) {
    }

    private static final Map<UUID, Mark> PENDING = new ConcurrentHashMap<>();
    private static final Map<UUID, Mark> ACTIVE = new ConcurrentHashMap<>();

    private MenuOrigins() {
    }

    public static void setTtlSeconds(int seconds) {
        pendingTtlMs = Math.max(1, seconds) * 1000L;
    }

    public static void mark(UUID id, String origin) {
        if (id != null && origin != null && !origin.isBlank()) {
            PENDING.put(id, new Mark(origin, System.currentTimeMillis()));
        }
    }

    /** Called whenever a dialog is about to show: adopts a fresh mark and keeps the chain alive. */
    public static void touch(UUID id) {
        if (id == null) {
            return;
        }
        long now = System.currentTimeMillis();
        Mark pending = PENDING.remove(id);
        if (pending != null && now - pending.at() <= pendingTtlMs) {
            ACTIVE.put(id, new Mark(pending.origin(), now));
            return;
        }
        ACTIVE.computeIfPresent(id, (k, m) -> now - m.at() <= ACTIVE_IDLE_MS ? new Mark(m.origin(), now) : null);
    }

    public static @Nullable String peek(UUID id) {
        if (id == null) {
            return null;
        }
        Mark m = ACTIVE.get(id);
        return m != null && System.currentTimeMillis() - m.at() <= ACTIVE_IDLE_MS ? m.origin() : null;
    }

    public static void clear(UUID id) {
        if (id == null) {
            return;
        }
        PENDING.remove(id);
        ACTIVE.remove(id);
    }

    /** @return true when the player was sent back to the origin (the caller must not close or reopen). */
    public static boolean returnTo(Player player) {
        String origin = peek(player.getUniqueId());
        clear(player.getUniqueId());
        if (origin == null) {
            return false;
        }
        switch (origin) {
            case HK_HUB -> {
                player.closeDialog();
                ClientModBridge.sendPayload(player, "open_hub", "{}");
            }
            case "zn", "zn admin", "zg" -> player.performCommand(origin);
            default -> {
                return false;
            }
        }
        return true;
    }
}
