/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.world;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.world.WorldProfile;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

public class WorldProfileService {

    private final ZellysNexus plugin;
    private final Map<String, WorldProfile> cache = new ConcurrentHashMap<>();
    private Function<String, WorldProfile> guardLookupOverride;
    private Function<String, String> multiverseLookupOverride;

    public WorldProfileService(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    public WorldProfile resolve(World world) {
        if (world == null) {
            return WorldProfile.defaultProfile("unknown");
        }
        return resolve(world.getName());
    }

    public WorldProfile resolve(String worldName) {
        if (worldName == null || worldName.isBlank()) {
            return WorldProfile.defaultProfile("unknown");
        }
        return cache.computeIfAbsent(worldName.toLowerCase(), this::resolveDirect);
    }

    public void clearCache() {
        cache.clear();
    }

    void setGuardLookupOverride(Function<String, WorldProfile> override) {
        this.guardLookupOverride = override;
    }

    void setMultiverseLookupOverride(Function<String, String> override) {
        this.multiverseLookupOverride = override;
    }

    private WorldProfile resolveDirect(String worldName) {
        // Step 1: Guard WorldProfileService if Guard is installed
        WorldProfile guardProfile = queryGuardProfile(worldName);
        if (guardProfile != null) {
            return guardProfile;
        }

        // Step 2: Nexus worlds.profiles fallback
        WorldProfile nexusFallback = queryNexusFallback(worldName);
        if (nexusFallback != null) {
            return nexusFallback;
        }

        // Step 3: Multiverse-Core alias if installed
        String mvAlias = queryMultiverseAlias(worldName);
        if (mvAlias != null && !mvAlias.isBlank()) {
            return new WorldProfile(
                    worldName,
                    mvAlias,
                    "default",
                    "default",
                    "default",
                    true,
                    true,
                    false
            );
        }

        // Step 4: Bukkit world name if world is loaded
        try {
            World bukkitWorld = Bukkit.getWorld(worldName);
            if (bukkitWorld != null) {
                return WorldProfile.defaultProfile(bukkitWorld.getName());
            }
        } catch (Throwable ex) {
            logLookupFailure("Bukkit world", worldName, ex);
        }

        // Step 5: Built-in default profile
        return WorldProfile.defaultProfile(worldName);
    }

    @SuppressWarnings("unchecked")
    private WorldProfile queryGuardProfile(String worldName) {
        if (guardLookupOverride != null) {
            return guardLookupOverride.apply(worldName);
        }
        try {
            Plugin guard = Bukkit.getPluginManager().getPlugin("ZellysGuard");
            if (guard == null || !guard.isEnabled()) {
                return null;
            }
            for (Class<?> serviceClass : Bukkit.getServicesManager().getKnownServices()) {
                if (serviceClass.getName().equals("dev.zellys.guard.world.WorldProfileService")) {
                    RegisteredServiceProvider<?> reg = Bukkit.getServicesManager().getRegistration(serviceClass);
                    if (reg != null) {
                        Object serviceInstance = reg.getProvider();
                        Method getProfileData = serviceInstance.getClass().getMethod("getProfileData", String.class);
                        Object result = getProfileData.invoke(serviceInstance, worldName);
                        if (result instanceof Map<?, ?> rawMap && !rawMap.isEmpty()) {
                            Map<String, Object> map = (Map<String, Object>) rawMap;
                            String world = String.valueOf(map.getOrDefault("world", worldName));
                            String alias = String.valueOf(map.getOrDefault("alias", worldName));
                            String chatProfile = String.valueOf(map.getOrDefault("chat_profile", "default"));
                            String tabProfile = String.valueOf(map.getOrDefault("tab_profile", "default"));
                            String deathProfile = String.valueOf(map.getOrDefault("death_profile", "default"));
                            boolean pvp = Boolean.parseBoolean(String.valueOf(map.getOrDefault("pvp", "true")));
                            boolean allowPranks = Boolean.parseBoolean(String.valueOf(map.getOrDefault("allow_pranks", "true")));
                            boolean keepInventory = Boolean.parseBoolean(String.valueOf(map.getOrDefault("keep_inventory", "false")));
                            return new WorldProfile(world, alias, chatProfile, tabProfile, deathProfile, pvp, allowPranks, keepInventory);
                        }
                    }
                }
            }
        } catch (Throwable ex) {
            logLookupFailure("Bukkit world", worldName, ex);
        }
        return null;
    }

    private WorldProfile queryNexusFallback(String worldName) {
        if (plugin == null || plugin.config() == null) {
            return null;
        }
        return null;
    }

    private String queryMultiverseAlias(String worldName) {
        if (multiverseLookupOverride != null) {
            return multiverseLookupOverride.apply(worldName);
        }
        try {
            Plugin mvPlugin = Bukkit.getPluginManager().getPlugin("Multiverse-Core");
            if (mvPlugin == null || !mvPlugin.isEnabled()) {
                return null;
            }
            Method getMVWorldManager = mvPlugin.getClass().getMethod("getMVWorldManager");
            Object worldManager = getMVWorldManager.invoke(mvPlugin);
            Method getMVWorld = worldManager.getClass().getMethod("getMVWorld", String.class);
            Object mvWorld = getMVWorld.invoke(worldManager, worldName);
            if (mvWorld != null) {
                Method getAlias = mvWorld.getClass().getMethod("getAlias");
                Object alias = getAlias.invoke(mvWorld);
                if (alias != null) {
                    return stripLegacyColor(alias.toString());
                }
            }
        } catch (Throwable ex) {
            logLookupFailure("Multiverse v2-4", worldName, ex);
            try {
                Plugin mvPlugin = Bukkit.getPluginManager().getPlugin("Multiverse-Core");
                if (mvPlugin == null || !mvPlugin.isEnabled()) {
                    return null;
                }
                Method getWorldManager = mvPlugin.getClass().getMethod("getWorldManager");
                Object worldManager = getWorldManager.invoke(mvPlugin);
                Method getWorld = worldManager.getClass().getMethod("getWorld", String.class);
                Object optionWorld = getWorld.invoke(worldManager, worldName);
                if (optionWorld != null) {
                    Method isDefined = optionWorld.getClass().getMethod("isDefined");
                    if (Boolean.TRUE.equals(isDefined.invoke(optionWorld))) {
                        Method get = optionWorld.getClass().getMethod("get");
                        Object mvWorld = get.invoke(optionWorld);
                        Method getAlias = mvWorld.getClass().getMethod("getAlias");
                        Object alias = getAlias.invoke(mvWorld);
                        if (alias != null) {
                            return stripLegacyColor(alias.toString());
                        }
                    }
                }
            } catch (Throwable ex2) {
                logLookupFailure("Multiverse v5 fallback", worldName, ex2);
            }
        }
        return null;
    }

    private void logLookupFailure(String source, String world, Throwable ex) {
        if (plugin != null && plugin.getLogger() != null) {
            plugin.getLogger().finest("WorldProfileService " + source + " lookup skipped for " + world + ": " + ex.getMessage());
        }
    }

    private static String stripLegacyColor(String input) {
        if (input == null) {
            return null;
        }
        return input.replaceAll("(?i)&[0-9a-fk-or]", "").replaceAll("(?i)\u00a7[0-9a-fk-or]", "");
    }
}
