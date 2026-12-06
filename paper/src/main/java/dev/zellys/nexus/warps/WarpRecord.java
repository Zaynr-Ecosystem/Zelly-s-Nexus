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
package dev.zellys.nexus.warps;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public record WarpRecord(
        String name,
        String world,
        double x,
        double y,
        double z,
        float yaw,
        float pitch
) {
    public Location toBukkitLocation() {
        World w = Bukkit.getWorld(world);
        if (w == null) return null;
        return new Location(w, x, y, z, yaw, pitch);
    }

    public static WarpRecord fromBukkitLocation(String name, Location loc) {
        String w = loc.getWorld() != null ? loc.getWorld().getName() : "world";
        return new WarpRecord(name, w, loc.getX(), loc.getY(), loc.getZ(), loc.getYaw(), loc.getPitch());
    }

    public WarpRecord withName(String newName) {
        return new WarpRecord(newName, world, x, y, z, yaw, pitch);
    }
}
