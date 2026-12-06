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
package dev.zellys.nexus.thread;

import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

public final class ThreadRouter {
    public static final boolean REGIONIZED = regionized();

    private ThreadRouter() {
    }

    public static void owner(Plugin plugin, CommandSender sender, Runnable action) {
        if (sender instanceof Entity entity) {
            if (ownsEntity(plugin, entity)) {
                action.run();
            } else if (entity.getScheduler() != null) {
                entity.getScheduler().run(plugin, task -> action.run(), null);
            } else {
                global(plugin, action);
            }
        } else {
            global(plugin, action);
        }
    }

    public static boolean ownsEntity(Plugin plugin, Entity entity) {
        try {
            return plugin.getServer().isOwnedByCurrentRegion(entity);
        } catch (ClassCastException pluginMadeEntity) {
            return !REGIONIZED && plugin.getServer().isPrimaryThread();
        }
    }

    public static void ownerLater(Plugin plugin, Entity entity, long ticks, Runnable action) {
        if (entity != null && entity.getScheduler() != null) {
            entity.getScheduler().runDelayed(plugin, task -> action.run(), null, Math.max(1L, ticks));
        } else {
            global(plugin, action);
        }
    }

    public static void region(Plugin plugin, Location location, Runnable action) {
        if (plugin.getServer().isOwnedByCurrentRegion(location)) {
            action.run();
        } else {
            plugin.getServer().getRegionScheduler().execute(plugin, location, action);
        }
    }

    public static void global(Plugin plugin, Runnable action) {
        if (plugin.getServer().isGlobalTickThread()) {
            action.run();
        } else {
            plugin.getServer().getGlobalRegionScheduler().execute(plugin, action);
        }
    }

    public static void async(Plugin plugin, Runnable action) {
        plugin.getServer().getAsyncScheduler().runNow(plugin, task -> action.run());
    }

    private static boolean regionized() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
