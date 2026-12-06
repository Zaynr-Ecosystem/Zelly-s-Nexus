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
package dev.zellys.nexus.homes;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.config.ModulePaths;
import dev.zellys.nexus.teleport.SafeLanding;
import dev.zellys.nexus.teleport.TeleportFeedback;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.thread.AsyncFileWriter;
import dev.zellys.nexus.thread.ThreadRouter;
import java.io.File;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;

public class HomesService {
    private final ZellysNexus plugin;
    private final Map<UUID, Map<String, HomeRecord>> playerHomes = new HashMap<>();
    private final Path homesFile;
    private final AsyncFileWriter writer;
    private final Map<UUID, Long> lastTeleportTime = new ConcurrentHashMap<>();

    private int defaultMaxHomes = 3;
    private int warmupSeconds = 3;
    private int cooldownSeconds = 5;
    private boolean cancelOnMove = true;
    private boolean cancelOnDamage = true;

    public HomesService(ZellysNexus plugin) {
        this.plugin = plugin;
        Path dataFolder = plugin != null ? plugin.getDataFolder().toPath() : Path.of("build", "test-data");
        this.homesFile = ModulePaths.resolveDataFile(dataFolder, "homes", "homes.yml");
        this.writer = new AsyncFileWriter(homesFile, (path, e) -> ConsoleLog.warning(plugin, TranslationKey.CONSOLE_FILE_WRITE_FAILED, path, e.getMessage()), AsyncFileWriter.on(plugin));
        loadConfig();
        loadHomes();
    }

    public void loadConfig() {
        if (plugin == null || plugin.getDataFolder() == null) return;
        File configFile = dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), "homes");
        if (!configFile.exists()) {
            try {
                dev.zellys.nexus.config.ModuleLayout.saveDefault(plugin, "homes");
            } catch (Exception e) { ConsoleLog.log(plugin, java.util.logging.Level.FINE, null, TranslationKey.CONSOLE_HOMES_DEFAULT_NOT_SAVED, e.getMessage()); }
        }
        if (configFile.exists()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(configFile);
            this.defaultMaxHomes = yaml.getInt("default-max-homes", 3);
            this.warmupSeconds = yaml.getInt("warmup-seconds", 3);
            this.cooldownSeconds = yaml.getInt("cooldown-seconds", 5);
            this.cancelOnMove = yaml.getBoolean("cancel-on-move", true);
            this.cancelOnDamage = yaml.getBoolean("cancel-on-damage", true);
        }
    }

    public static boolean isValidHomeName(String name) {
        if (name == null || name.isBlank()) return false;
        String trimmed = name.trim();
        if (trimmed.length() < 1 || trimmed.length() > 24) return false;
        return trimmed.matches("^[A-Za-z0-9_-]+$");
    }

    public int warmupSeconds() {
        return warmupSeconds;
    }

    public int cooldownSeconds() {
        return cooldownSeconds;
    }

    public boolean cancelOnMove() {
        return cancelOnMove;
    }

    public boolean cancelOnDamage() {
        return cancelOnDamage;
    }

    public Map<String, HomeRecord> getHomes(UUID uuid) {
        Map<String, HomeRecord> map = playerHomes.get(uuid);
        return map != null ? Collections.unmodifiableMap(map) : Collections.emptyMap();
    }

    public HomeRecord getHome(UUID uuid, String name) {
        if (uuid == null || name == null) return null;
        Map<String, HomeRecord> map = playerHomes.get(uuid);
        if (map == null) return null;
        return map.get(name.toLowerCase(Locale.ROOT));
    }

    /** The home of that name only if its owner made it public, otherwise null. */
    public HomeRecord publicHome(UUID owner, String name) {
        HomeRecord home = getHome(owner, name);
        return home != null && home.isPublic() ? home : null;
    }

    /** Every public home of the other players. */
    public java.util.List<Map.Entry<UUID, HomeRecord>> publicHomes(UUID viewer) {
        java.util.List<Map.Entry<UUID, HomeRecord>> out = new java.util.ArrayList<>();
        playerHomes.forEach((owner, homes) -> {
            if (!owner.equals(viewer)) {
                homes.values().stream().filter(HomeRecord::isPublic)
                        .forEach(home -> out.add(Map.entry(owner, home)));
            }
        });
        out.sort(java.util.Comparator.comparing(e -> e.getValue().name()));
        return out;
    }

    public int getMaxHomes(Player player) {
        if (player == null) return defaultMaxHomes;
        if (player.hasPermission("zn.homes.limit.unlimited") || player.hasPermission("zn.homes.bypass.limit") || player.hasPermission("zn.homes.admin")) {
            return 100;
        }
        int max = defaultMaxHomes;
        int metaLimit = dev.zellys.nexus.integration.LuckPermsHook.getMetaInt(player, "nexus.homes.max", -1);
        if (metaLimit > 0) {
            max = Math.max(max, metaLimit);
        }
        for (PermissionAttachmentInfo info : player.getEffectivePermissions()) {
            String perm = info.getPermission().toLowerCase(Locale.ROOT);
            if (perm.startsWith("zn.homes.limit.")) {
                try {
                    int val = Integer.parseInt(perm.substring("zn.homes.limit.".length()));
                    if (val > max) max = val;
                } catch (NumberFormatException e) { continue; }
            }
        }
        return max;
    }

    public boolean setHome(Player player, String name) {
        if (player == null || name == null || name.isBlank()) return false;
        dev.zellys.nexus.auth.AuthWorldManager awm = dev.zellys.nexus.auth.AuthModule.worldManager();
        if (awm != null && awm.isAuthWorld(player.getWorld())) return false;
        String key = name.trim().toLowerCase(Locale.ROOT);
        Map<String, HomeRecord> map = playerHomes.computeIfAbsent(player.getUniqueId(), k -> new LinkedHashMap<>());

        if (!map.containsKey(key)) {
            int max = getMaxHomes(player);
            if (map.size() >= max) {
                return false;
            }
        }

        HomeRecord record = HomeRecord.fromBukkitLocation(name.trim(), player.getLocation(), false);
        map.put(key, record);
        saveHomes();
        dev.zellys.nexus.integration.ClientModBridge.broadcastHubData();
        return true;
    }

    public int importHomes(UUID uuid, java.util.Collection<HomeRecord> records) {
        Map<String, HomeRecord> map = playerHomes.computeIfAbsent(uuid, k -> new LinkedHashMap<>());
        int added = 0;
        for (HomeRecord record : records) {
            if (map.putIfAbsent(record.name().trim().toLowerCase(Locale.ROOT), record) == null) {
                added++;
            }
        }
        if (added > 0) {
            saveHomes();
        }
        return added;
    }

    public boolean deleteHome(UUID uuid, String name) {
        if (uuid == null || name == null) return false;
        String key = name.trim().toLowerCase(Locale.ROOT);
        Map<String, HomeRecord> map = playerHomes.get(uuid);
        if (map == null) return false;
        HomeRecord removed = map.remove(key);
        if (removed != null) {
            saveHomes();
            dev.zellys.nexus.integration.ClientModBridge.broadcastHubData();
            return true;
        }
        return false;
    }

    public boolean renameHome(UUID uuid, String oldName, String newName) {
        if (uuid == null || oldName == null || newName == null || newName.isBlank()) return false;
        String oldKey = oldName.trim().toLowerCase(Locale.ROOT);
        String newKey = newName.trim().toLowerCase(Locale.ROOT);
        Map<String, HomeRecord> map = playerHomes.get(uuid);
        if (map == null || !map.containsKey(oldKey) || map.containsKey(newKey)) return false;

        HomeRecord record = map.remove(oldKey);
        map.put(newKey, record.withName(newName.trim()));
        saveHomes();
        dev.zellys.nexus.integration.ClientModBridge.broadcastHubData();
        return true;
    }

    public boolean setPublic(UUID uuid, String name, boolean isPublic) {
        if (uuid == null || name == null) return false;
        String key = name.trim().toLowerCase(Locale.ROOT);
        Map<String, HomeRecord> map = playerHomes.get(uuid);
        if (map == null || !map.containsKey(key)) return false;

        HomeRecord record = map.get(key);
        map.put(key, record.withPublic(isPublic));
        saveHomes();
        return true;
    }

    public void teleportToHome(Player player, HomeRecord home) {
        if (player == null || home == null) return;
        Location target = home.toBukkitLocation();
        if (target == null) {
            Messages.send(player, plugin.translator(), TranslationKey.HOMES_NOT_FOUND, home.name());
            return;
        }

        boolean bypassCooldown = player.hasPermission("zn.homes.bypass.cooldown");
        if (cooldownSeconds > 0 && !bypassCooldown) {
            long readyAt = lastTeleportTime.getOrDefault(player.getUniqueId(), 0L) + cooldownSeconds * 1000L;
            long now = System.currentTimeMillis();
            if (now < readyAt) {
                long remaining = (readyAt - now + 999L) / 1000L;
                Messages.send(player, plugin.translator(), TranslationKey.HOMES_COOLDOWN, remaining);
                return;
            }
        }

        boolean bypassWarmup = player.hasPermission("zn.homes.bypass.warmup");
        if (warmupSeconds <= 0 || bypassWarmup) {
            ThreadRouter.owner(plugin, player, () -> arrive(player, target, home));
            return;
        }

        Messages.send(player, plugin.translator(), TranslationKey.HOMES_TELEPORTING, home.name(), warmupSeconds);
        TeleportFeedback.warmup(plugin, player, warmupSeconds, cancelOnMove, cancelOnDamage,
                () -> Messages.send(player, plugin.translator(), TranslationKey.HOMES_TELEPORT_CANCELLED),
                () -> arrive(player, target, home));
    }

    private void arrive(Player player, Location target, HomeRecord home) {
        SafeLanding.teleport(plugin, player, target, ok -> {
            if (!Boolean.TRUE.equals(ok)) {
                return;
            }
            TeleportFeedback.arrive(plugin, target);
            lastTeleportTime.put(player.getUniqueId(), System.currentTimeMillis());
            ThreadRouter.owner(plugin, player, () -> Messages.send(player, plugin.translator(), TranslationKey.HOMES_TELEPORT_SUCCESS, home.name()));
        });
    }
    public int defaultMaxHomes() {
        return defaultMaxHomes;
    }

    private void loadHomes() {
        if (homesFile == null || !homesFile.toFile().exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(homesFile.toFile());
        ConfigurationSection root = yaml.getConfigurationSection("players");
        if (root != null) {
            for (String uuidStr : root.getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidStr);
                    ConfigurationSection playerSec = root.getConfigurationSection(uuidStr);
                    if (playerSec != null) {
                        Map<String, HomeRecord> map = new LinkedHashMap<>();
                        for (String homeKey : playerSec.getKeys(false)) {
                            String name = playerSec.getString(homeKey + ".name", homeKey);
                            String world = playerSec.getString(homeKey + ".world", "world");
                            double x = playerSec.getDouble(homeKey + ".x");
                            double y = playerSec.getDouble(homeKey + ".y");
                            double z = playerSec.getDouble(homeKey + ".z");
                            float yaw = (float) playerSec.getDouble(homeKey + ".yaw", 0.0);
                            float pitch = (float) playerSec.getDouble(homeKey + ".pitch", 0.0);
                            boolean isPub = playerSec.getBoolean(homeKey + ".public", false);
                            map.put(homeKey.toLowerCase(Locale.ROOT), new HomeRecord(name, world, x, y, z, yaw, pitch, isPub));
                        }
                        playerHomes.put(uuid, map);
                    }
                } catch (IllegalArgumentException e) { if (plugin != null) ConsoleLog.log(plugin, java.util.logging.Level.FINE, null, TranslationKey.CONSOLE_HOMES_BAD_UUID, uuidStr); }
            }
        }
    }

    private void saveHomes() {
        if (homesFile == null) return;
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<UUID, Map<String, HomeRecord>> entry : playerHomes.entrySet()) {
            String prefix = "players." + entry.getKey().toString();
            for (Map.Entry<String, HomeRecord> hEntry : entry.getValue().entrySet()) {
                HomeRecord h = hEntry.getValue();
                String path = prefix + "." + hEntry.getKey();
                yaml.set(path + ".name", h.name());
                yaml.set(path + ".world", h.world());
                yaml.set(path + ".x", h.x());
                yaml.set(path + ".y", h.y());
                yaml.set(path + ".z", h.z());
                yaml.set(path + ".yaw", h.yaw());
                yaml.set(path + ".pitch", h.pitch());
                yaml.set(path + ".public", h.isPublic());
            }
        }
        writer.write(yaml.saveToString());
    }

    /** Writes any pending change now; called when the module or the plugin shuts down. */
    public void flush() {
        writer.flush();
    }

    public void forget(java.util.Set<UUID> ids) {
        if (playerHomes.keySet().removeAll(ids)) {
            saveHomes();
        }
        ids.forEach(lastTeleportTime::remove);
    }
}
