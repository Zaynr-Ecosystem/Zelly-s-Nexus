/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.auth;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.config.ModulePaths;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.thread.ThreadRouter;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AuthWorldManager {
    private final ZellysNexus plugin;
    private final NexusConfig.AuthSettings settings;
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
                } catch (Exception ignored) {
                }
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
        if (authWorld == null) {
            WorldCreator creator = new WorldCreator(worldName);
            creator.type(WorldType.FLAT);
            creator.generateStructures(false);
            creator.generator(new ChunkGenerator() {
                @Override
                public ChunkData generateChunkData(World world, Random random, int x, int z, BiomeGrid biome) {
                    ChunkData data = Bukkit.createChunkData(world);
                    data.setRegion(0, world.getMinHeight(), 0, 16, world.getMaxHeight(), 16, Material.AIR);
                    return data;
                }
            });
            authWorld = creator.createWorld();
        }
        if (authWorld != null) {
            authWorld.setPVP(false);
            applyRules(authWorld);
            authWorld.setTime(6000L);

            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    authWorld.getBlockAt(x, 64, z).setType(Material.BARRIER);
                }
            }
            spawnLocation = new Location(authWorld, 0.5, 65.0, 0.5, 0.0f, 0.0f);
            authWorld.setSpawnLocation(spawnLocation);
        }
    }

    @SuppressWarnings("removal")
    private static void applyRules(World world) {
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        world.setGameRule(GameRule.KEEP_INVENTORY, true);
    }

    public boolean isAuthWorld(World world) {
        return authWorld != null && world != null && world.getUID().equals(authWorld.getUID());
    }

    public Location spawnLocation() {
        return spawnLocation;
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
            player.teleport(spawnLocation);
            for (Player p : authWorld.getPlayers()) {
                if (!p.equals(player)) {
                    player.hidePlayer(plugin, p);
                    p.hidePlayer(plugin, player);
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
            World defaultWorld = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
            dest = defaultWorld != null ? defaultWorld.getSpawnLocation() : null;
        }
        removeSavedLocation(player.getUniqueId());

        if (dest != null) {
            final Location target = dest;
            ThreadRouter.owner(plugin, player, () -> {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    player.showPlayer(plugin, p);
                    p.showPlayer(plugin, player);
                }
                player.teleport(target);
            });
        }
    }
}
