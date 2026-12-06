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
package dev.zellys.nexus.jail;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public final class JailData {
    private JailData() {
    }

    public record JailLocation(String name, String world, double x, double y, double z, float yaw, float pitch) {
        public Location toBukkitLocation() {
            World w = Bukkit.getWorld(world);
            if (w == null) return null;
            return new Location(w, x, y, z, yaw, pitch);
        }

        public static JailLocation fromBukkitLocation(String name, Location loc) {
            String w = loc.getWorld() != null ? loc.getWorld().getName() : "world";
            return new JailLocation(name, w, loc.getX(), loc.getY(), loc.getZ(), loc.getYaw(), loc.getPitch());
        }
    }

    public record JailedRecord(
            String uuid,
            String name,
            String jailName,
            long expireEpochMs,
            String reason,
            String prevWorld,
            double prevX,
            double prevY,
            double prevZ
    ) {
        public boolean isExpired() {
            return expireEpochMs > 0 && System.currentTimeMillis() >= expireEpochMs;
        }

        public long remainingSeconds() {
            if (expireEpochMs <= 0) return Long.MAX_VALUE;
            long rem = (expireEpochMs - System.currentTimeMillis()) / 1000L;
            return Math.max(0, rem);
        }

        public Location prevBukkitLocation() {
            if (prevWorld == null) return null;
            World w = Bukkit.getWorld(prevWorld);
            if (w == null) return null;
            return new Location(w, prevX, prevY, prevZ);
        }
    }
}
