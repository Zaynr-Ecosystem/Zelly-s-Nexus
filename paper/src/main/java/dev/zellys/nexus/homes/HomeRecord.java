/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.homes;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public record HomeRecord(
        String name,
        String world,
        double x,
        double y,
        double z,
        float yaw,
        float pitch,
        boolean isPublic
) {
    public Location toBukkitLocation() {
        World w = Bukkit.getWorld(world);
        if (w == null) return null;
        return new Location(w, x, y, z, yaw, pitch);
    }

    public static HomeRecord fromBukkitLocation(String name, Location loc, boolean isPublic) {
        String w = loc.getWorld() != null ? loc.getWorld().getName() : "world";
        return new HomeRecord(name, w, loc.getX(), loc.getY(), loc.getZ(), loc.getYaw(), loc.getPitch(), isPublic);
    }

    public HomeRecord withName(String newName) {
        return new HomeRecord(newName, world, x, y, z, yaw, pitch, isPublic);
    }

    public HomeRecord withPublic(boolean newPublic) {
        return new HomeRecord(name, world, x, y, z, yaw, pitch, newPublic);
    }
}
