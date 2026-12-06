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

import dev.zellys.nexus.thread.AsyncFailures;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.config.ModulePaths;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.thread.ThreadRouter;
import org.bukkit.Bukkit;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AuthWorldManager {
    private final ZellysNexus plugin;
    private volatile NexusConfig.AuthSettings settings;
    private final YamlStore store;
    private final Map<UUID, Location> originalLocations = new ConcurrentHashMap<>();
    private World authWorld;
    private Location spawnLocation;

    public AuthWorldManager(ZellysNexus plugin, NexusConfig.AuthSettings settings) {
        this.plugin = plugin;
        this.settings = settings;
        Path storePath = ModulePaths.resolveDataFile(plugin.getDataFolder().toPath(), "auth", "auth_locations.yml");
        this.store = new YamlStore(storePath);
        loadStore();
        if (settings.isolatedWorld()) {
            initWorld();
        }
    }

    AuthWorldManager(NexusConfig.AuthSettings settings, Path storePath) {
        this.plugin = null;
        this.settings = settings;
        this.store = new YamlStore(storePath);
        loadStore();
    }

    public void update(NexusConfig.AuthSettings updated) {
        if (updated != null) {
            this.settings = updated;
            if (updated.isolatedWorld() && authWorld == null) {
                World existing = Bukkit.getWorld(updated.isolatedWorldName());
                if (existing != null) {
                    authWorld = existing;
                    authWorld.setGameRule(GameRules.PVP, false);
                    applyRules(authWorld);
                    authWorld.setTime(6000L);
                    spawnLocation = new Location(authWorld, 0.5, 65.0, 0.5, 0.0f, 0.0f);
                } else if (ThreadRouter.REGIONIZED) {
                    if (plugin != null) {
                        ConsoleLog.warning(plugin, TranslationKey.CONSOLE_AUTH_WORLD_FOLIA_RUNTIME, updated.isolatedWorldName());
                    }
                } else {
                    initWorld();
                }
            }
        }
    }

    public Location getSavedLocation(UUID uuid) {
        return uuid != null ? originalLocations.get(uuid) : null;
    }

    public void setSavedLocation(UUID uuid, Location loc) {
        if (uuid != null && loc != null && !isAuthWorld(loc.getWorld())) {
            saveLocation(uuid, loc);
        }
    }

    private synchronized void loadStore() {
        Map<String, Object> all = store.load();
        for (Map.Entry<String, Object> entry : all.entrySet()) {
            if (entry.getValue() instanceof Map<?, ?> data) {
                try {
                    UUID uuid = UUID.fromString(entry.getKey());
                    String worldName = (String) data.get("world");
                    World w = worldName != null ? Bukkit.getWorld(worldName) : null;
                    if (w != null) {
                        double x = ((Number) data.get("x")).doubleValue();
                        double y = ((Number) data.get("y")).doubleValue();
                        double z = ((Number) data.get("z")).doubleValue();
                        float yaw = data.containsKey("yaw") ? ((Number) data.get("yaw")).floatValue() : 0.0f;
                        float pitch = data.containsKey("pitch") ? ((Number) data.get("pitch")).floatValue() : 0.0f;
                        originalLocations.put(uuid, new Location(w, x, y, z, yaw, pitch));
                    }
                } catch (Exception e) { if (plugin != null) ConsoleLog.log(plugin, java.util.logging.Level.FINE, null, TranslationKey.CONSOLE_AUTH_LOCATION_INVALID, e.getMessage()); }
            }
        }
    }

    private synchronized void persistAll() {
        Map<String, Object> map = new LinkedHashMap<>();
        for (Map.Entry<UUID, Location> entry : originalLocations.entrySet()) {
            Location loc = entry.getValue();
            if (loc != null && !isAuthWorld(loc.getWorld())) {
                Map<String, Object> d = new LinkedHashMap<>();
                d.put("world", loc.getWorld().getName());
                d.put("x", loc.getX());
                d.put("y", loc.getY());
                d.put("z", loc.getZ());
                d.put("yaw", loc.getYaw());
                d.put("pitch", loc.getPitch());
                map.put(entry.getKey().toString(), d);
            }
        }
        store.save(map);
    }

    private void saveLocation(UUID uuid, Location loc) {
        if (loc == null || isAuthWorld(loc.getWorld())) {
            return;
        }
        originalLocations.put(uuid, loc);
        persistAll();
    }

    private void removeSavedLocation(UUID uuid) {
        originalLocations.remove(uuid);
        persistAll();
    }

    @SuppressWarnings("unchecked")
    private void initWorld() {
        String worldName = settings.isolatedWorldName();
        authWorld = Bukkit.getWorld(worldName);
        if (authWorld == null && ThreadRouter.REGIONIZED) {
            // Platform limit: Folia's createWorld always throws UnsupportedOperationException, so the limbo world cannot
            // exist there. Nothing is broken and nothing needs doing: players are held (frozen, gated) where they are.
            if (plugin != null) {
                ConsoleLog.info(plugin, TranslationKey.CONSOLE_AUTH_WORLD_FOLIA_UNUSED, worldName);
            }
            return;
        }
        if (authWorld == null) {
            WorldCreator creator = new WorldCreator(worldName);
            creator.type(WorldType.FLAT);
            creator.generateStructures(false);
            // No staged generation method is overridden, so every chunk stays empty: a void world.
            creator.generator(new ChunkGenerator() { });
            try {
                authWorld = creator.createWorld();
            } catch (RuntimeException | LinkageError e) {
                if (plugin != null) {
                    ConsoleLog.log(plugin, java.util.logging.Level.WARNING, e, TranslationKey.CONSOLE_AUTH_WORLD_FAILED, worldName, e);
                }
                return;
            }
        }
        if (authWorld != null) {
            authWorld.setGameRule(GameRules.PVP, false);
            applyRules(authWorld);
            authWorld.setTime(6000L);

            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    final int bx = x;
                    final int bz = z;
                    Location blockLoc = new Location(authWorld, bx, 64, bz);
                    if (plugin != null && plugin.getServer() != null && plugin.getServer().getRegionScheduler() != null) {
                        ThreadRouter.region(plugin, blockLoc, () -> authWorld.getBlockAt(bx, 64, bz).setType(Material.BARRIER));
                    } else {
                        authWorld.getBlockAt(bx, 64, bz).setType(Material.BARRIER);
                    }
                }
            }
            spawnLocation = new Location(authWorld, 0.5, 65.0, 0.5, 0.0f, 0.0f);
            authWorld.setSpawnLocation(spawnLocation);
        }
    }

    private static void applyRules(World world) {
        world.setGameRule(GameRules.SPAWN_MOBS, false);
        world.setGameRule(GameRules.ADVANCE_TIME, false);
        world.setGameRule(GameRules.ADVANCE_WEATHER, false);
        world.setGameRule(GameRules.KEEP_INVENTORY, true);
    }

    public boolean isAuthWorld(World world) {
        return authWorld != null && world != null && world.getUID().equals(authWorld.getUID());
    }

    public boolean isAuthWorld(String worldName) {
        if (worldName == null || worldName.isBlank()) {
            return false;
        }
        if (authWorld != null && authWorld.getName().equalsIgnoreCase(worldName)) {
            return true;
        }
        return settings.isolatedWorld() && settings.isolatedWorldName() != null
                && settings.isolatedWorldName().equalsIgnoreCase(worldName);
    }

    public Location spawnLocation() {
        return spawnLocation;
    }

    public String worldName() {
        return settings.isolatedWorldName();
    }

    public void handleUnauthedJoin(Player player) {
        if (!settings.isolatedWorld() || authWorld == null || spawnLocation == null) {
            return;
        }
        Location current = player.getLocation();
        if (!isAuthWorld(current.getWorld())) {
            saveLocation(player.getUniqueId(), current);
        }
        ThreadRouter.owner(plugin, player, () -> {
            AsyncFailures.logged(player.teleportAsync(spawnLocation));
            for (Player p : authWorld.getPlayers()) {
                if (!p.equals(player)) {
                    player.hidePlayer(plugin, p);
                    ThreadRouter.owner(plugin, p, () -> {
                        if (p.isOnline() && player.isOnline()) {
                            p.hidePlayer(plugin, player);
                        }
                    });
                }
            }
        });
    }

    public void teleportBack(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        Location dest = originalLocations.get(player.getUniqueId());
        if (dest == null || isAuthWorld(dest.getWorld())) {
            List<World> worlds = Bukkit.getWorlds();
            World defaultWorld = (worlds == null || worlds.isEmpty()) ? null : worlds.get(0);
            dest = defaultWorld != null ? defaultWorld.getSpawnLocation() : null;
        }
        removeSavedLocation(player.getUniqueId());

        if (dest != null) {
            final Location target = dest;
            ThreadRouter.owner(plugin, player, () -> {
                AuthModule.clearLoginEffects(player);
                for (Player p : Bukkit.getOnlinePlayers()) {
                    player.showPlayer(plugin, p);
                    ThreadRouter.owner(plugin, p, () -> {
                        if (p.isOnline() && player.isOnline()) {
                            p.showPlayer(plugin, player);
                        }
                    });
                }
                AsyncFailures.logged(player.teleportAsync(target));
            });
        }
    }

    public void forget(UUID uuid) {
        removeSavedLocation(uuid);
    }
}
