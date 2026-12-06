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

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.TextFormat;
import dev.zellys.nexus.thread.ThreadRouter;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.ToolkitModule;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.jetbrains.annotations.Nullable;

public final class WarpHolograms {
    public record Settings(boolean enabled, boolean warps, boolean spawn, double height) {
        public static Settings load(@Nullable File file) {
            if (file == null || !file.isFile()) {
                return new Settings(false, true, true, 2.2);
            }
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            return new Settings(yaml.getBoolean("holograms.enabled", false), yaml.getBoolean("holograms.warps", true),
                yaml.getBoolean("holograms.spawn", true), Math.max(0, Math.min(10, yaml.getDouble("holograms.height", 2.2))));
        }
    }

    record Target(Location location, String text) {
    }

    private record Placed(UUID entity, Target target) {
    }

    private final ZellysNexus plugin;
    private final WarpsService warps;
    private final Map<String, Placed> placed = new ConcurrentHashMap<>();
    private volatile Settings settings;
    private ScheduledTask task;

    public WarpHolograms(ZellysNexus plugin, WarpsService warps, Settings settings) {
        this.plugin = plugin;
        this.warps = warps;
        this.settings = settings;
    }

    public synchronized void start(Settings updated) {
        this.settings = updated;
        if (task == null) {
            task = plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(plugin, t -> sync(), 40L, 100L);
        }
    }

    public synchronized void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        for (String key : Map.copyOf(placed).keySet()) {
            despawn(key);
        }
    }

    Map<String, Target> desired() {
        Map<String, Target> out = new HashMap<>();
        Settings s = settings;
        if (!s.enabled()) {
            return out;
        }
        if (s.warps()) {
            for (WarpRecord warp : warps.getAllWarps().values()) {
                Location loc = warp.toBukkitLocation();
                if (loc != null) {
                    out.put("warp:" + warp.name().toLowerCase(java.util.Locale.ROOT),
                        new Target(lift(loc, s.height()), plugin.translator().get(TranslationKey.HOLOGRAM_WARP, warp.name(), warp.name())));
                }
            }
        }
        ToolkitData data = ToolkitModule.activeData();
        if (s.spawn() && data != null) {
            for (Map.Entry<String, Object> entry : data.spawnData.entrySet()) {
                if (entry.getValue() instanceof Location loc && loc.getWorld() != null) {
                    out.put("spawn:" + entry.getKey(), new Target(lift(loc, s.height()), plugin.translator().get(TranslationKey.HOLOGRAM_SPAWN)));
                }
            }
        }
        return out;
    }

    private static Location lift(Location loc, double height) {
        Location copy = loc.clone().add(0, height, 0);
        copy.setYaw(0);
        copy.setPitch(0);
        return copy;
    }

    void sync() {
        Map<String, Target> want = desired();
        for (String key : Map.copyOf(placed).keySet()) {
            Placed current = placed.get(key);
            if (current != null && !Objects.equals(current.target(), want.get(key))) {
                despawn(key);
            }
        }
        for (Map.Entry<String, Target> entry : want.entrySet()) {
            Location loc = entry.getValue().location();
            ThreadRouter.region(plugin, loc, () -> ensure(entry.getKey(), entry.getValue()));
        }
    }

    private void ensure(String key, Target target) {
        Location loc = target.location();
        if (!loc.isChunkLoaded()) {
            return;
        }
        Placed current = placed.get(key);
        if (current != null) {
            Entity existing = plugin.getServer().getEntity(current.entity());
            if (existing != null && existing.isValid()) {
                return;
            }
        }
        TextDisplay display = loc.getWorld().spawn(loc, TextDisplay.class, d -> {
            d.setPersistent(false);
            d.text(TextFormat.parse(target.text()));
            d.setBillboard(Display.Billboard.CENTER);
            d.setSeeThrough(false);
            d.setShadowed(true);
        });
        placed.put(key, new Placed(display.getUniqueId(), target));
    }

    private void despawn(String key) {
        Placed current = placed.remove(key);
        if (current == null) {
            return;
        }
        Runnable remove = () -> {
            Entity entity = plugin.getServer().getEntity(current.entity());
            if (entity != null) {
                entity.remove();
            }
        };
        if (plugin.isEnabled()) {
            ThreadRouter.region(plugin, current.target().location(), remove);
        } else {
            remove.run();
        }
    }
}
