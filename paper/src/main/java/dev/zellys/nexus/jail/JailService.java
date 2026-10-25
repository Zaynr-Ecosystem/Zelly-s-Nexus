/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.jail;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.config.ModulePaths;
import dev.zellys.nexus.thread.ThreadRouter;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class JailService {
    private final ZellysNexus plugin;
    private final Map<String, JailData.JailLocation> jails = new HashMap<>();
    private final Map<UUID, JailData.JailedRecord> jailedPlayers = new HashMap<>();

    private String defaultDuration = "15m";
    private final Set<String> blockedCommands = new HashSet<>();
    private boolean blockChat = true;
    private boolean releaseToPreviousLocation = true;

    private final Path jailsFile;
    private final Path jailedFile;

    public JailService(ZellysNexus plugin) {
        this.plugin = plugin;
        Path dataFolder = plugin != null ? plugin.getDataFolder().toPath() : Path.of(".");
        this.jailsFile = ModulePaths.resolveDataFile(dataFolder, "jail", "jails.yml");
        this.jailedFile = ModulePaths.resolveDataFile(dataFolder, "jail", "jailed-players.yml");
        loadConfig();
        loadJails();
        loadJailed();
    }

    public void loadConfig() {
        if (plugin == null || plugin.getDataFolder() == null) return;
        File configFile = new File(new File(plugin.getDataFolder(), "modules/jail"), "config.yml");
        if (configFile.exists()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(configFile);
            this.defaultDuration = yaml.getString("default-duration", "15m");
            this.blockChat = yaml.getBoolean("block-chat", true);
            this.releaseToPreviousLocation = yaml.getBoolean("release-to-previous-location", true);
            this.blockedCommands.clear();
            for (String cmd : yaml.getStringList("blocked-commands")) {
                if (cmd != null && !cmd.isBlank()) {
                    blockedCommands.add(cmd.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
    }

    public boolean addJail(String name, Location loc) {
        if (name == null || loc == null) return false;
        String key = name.toLowerCase(Locale.ROOT);
        jails.put(key, JailData.JailLocation.fromBukkitLocation(name, loc));
        saveJails();
        return true;
    }

    public boolean deleteJail(String name) {
        if (name == null) return false;
        String key = name.toLowerCase(Locale.ROOT);
        JailData.JailLocation removed = jails.remove(key);
        if (removed != null) {
            saveJails();
            return true;
        }
        return false;
    }

    public JailData.JailLocation getJail(String name) {
        if (name == null) return null;
        return jails.get(name.toLowerCase(Locale.ROOT));
    }

    public List<String> getJailNames() {
        List<String> list = new ArrayList<>(jails.keySet());
        Collections.sort(list);
        return list;
    }

    public boolean jailPlayer(Player player, String jailName, long durationMillis, String reason) {
        if (player == null || jailName == null) return false;
        JailData.JailLocation jail = getJail(jailName);
        if (jail == null) return false;

        Location prev = player.getLocation();
        String pWorld = prev.getWorld() != null ? prev.getWorld().getName() : "world";
        long expireEpoch = durationMillis > 0 ? System.currentTimeMillis() + durationMillis : -1L;
        String finalReason = reason != null && !reason.isBlank() ? reason : "Staff disciplinary action";

        JailData.JailedRecord record = new JailData.JailedRecord(
                player.getUniqueId().toString(),
                player.getName(),
                jail.name(),
                expireEpoch,
                finalReason,
                pWorld,
                prev.getX(),
                prev.getY(),
                prev.getZ()
        );

        jailedPlayers.put(player.getUniqueId(), record);
        saveJailed();

        Location jailLoc = jail.toBukkitLocation();
        if (jailLoc != null) {
            ThreadRouter.owner(plugin, player, () -> player.teleportAsync(jailLoc));
        }
        return true;
    }

    public boolean unjailPlayer(UUID uuid) {
        if (uuid == null) return false;
        JailData.JailedRecord record = jailedPlayers.remove(uuid);
        if (record == null) return false;
        saveJailed();

        Player player = Bukkit.getPlayer(uuid);
        if (player != null && player.isOnline()) {
            Location target = null;
            if (releaseToPreviousLocation) {
                target = record.prevBukkitLocation();
            }
            if (target == null && Bukkit.getWorlds() != null && !Bukkit.getWorlds().isEmpty()) {
                target = Bukkit.getWorlds().get(0).getSpawnLocation();
            }
            if (target != null) {
                Location finalTarget = target;
                ThreadRouter.owner(plugin, player, () -> player.teleportAsync(finalTarget));
            }
        }
        return true;
    }

    public boolean unjailPlayer(String name) {
        if (name == null) return false;
        for (Map.Entry<UUID, JailData.JailedRecord> entry : jailedPlayers.entrySet()) {
            if (entry.getValue().name().equalsIgnoreCase(name)) {
                return unjailPlayer(entry.getKey());
            }
        }
        return false;
    }

    public boolean isJailed(UUID uuid) {
        if (uuid == null) return false;
        JailData.JailedRecord record = jailedPlayers.get(uuid);
        if (record == null) return false;
        if (record.isExpired()) {
            unjailPlayer(uuid);
            return false;
        }
        return true;
    }

    public JailData.JailedRecord getJailedRecord(UUID uuid) {
        return jailedPlayers.get(uuid);
    }

    public List<JailData.JailedRecord> getAllJailed() {
        return new ArrayList<>(jailedPlayers.values());
    }

    public boolean isCommandBlocked(String commandLine) {
        if (commandLine == null) return false;
        String base = commandLine.trim().split(" ")[0].toLowerCase(Locale.ROOT);
        return blockedCommands.contains(base);
    }

    public boolean isChatBlocked() {
        return blockChat;
    }

    public String defaultDuration() {
        return defaultDuration;
    }

    public static long parseDurationMillis(String text) {
        if (text == null || text.isBlank()) return 15 * 60 * 1000L;
        String clean = text.trim().toLowerCase(Locale.ROOT);
        long mult = 60 * 1000L;
        if (clean.endsWith("s")) {
            mult = 1000L;
            clean = clean.substring(0, clean.length() - 1);
        } else if (clean.endsWith("m")) {
            mult = 60 * 1000L;
            clean = clean.substring(0, clean.length() - 1);
        } else if (clean.endsWith("h")) {
            mult = 60 * 60 * 1000L;
            clean = clean.substring(0, clean.length() - 1);
        } else if (clean.endsWith("d")) {
            mult = 24 * 60 * 60 * 1000L;
            clean = clean.substring(0, clean.length() - 1);
        }
        try {
            long val = Long.parseLong(clean);
            return Math.max(1000L, val * mult);
        } catch (NumberFormatException e) {
            return 15 * 60 * 1000L;
        }
    }

    public static String formatDuration(long seconds) {
        if (seconds <= 0) return "0s";
        if (seconds >= 86400) {
            return (seconds / 86400) + "d " + ((seconds % 86400) / 3600) + "h";
        }
        if (seconds >= 3600) {
            return (seconds / 3600) + "h " + ((seconds % 3600) / 60) + "m";
        }
        if (seconds >= 60) {
            return (seconds / 60) + "m " + (seconds % 60) + "s";
        }
        return seconds + "s";
    }

    private void loadJails() {
        if (jailsFile == null || !jailsFile.toFile().exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(jailsFile.toFile());
        ConfigurationSection sec = yaml.getConfigurationSection("jails");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                String world = sec.getString(key + ".world", "world");
                double x = sec.getDouble(key + ".x");
                double y = sec.getDouble(key + ".y");
                double z = sec.getDouble(key + ".z");
                float yaw = (float) sec.getDouble(key + ".yaw", 0.0);
                float pitch = (float) sec.getDouble(key + ".pitch", 0.0);
                jails.put(key.toLowerCase(Locale.ROOT), new JailData.JailLocation(key, world, x, y, z, yaw, pitch));
            }
        }
    }

    private void saveJails() {
        if (jailsFile == null) return;
        try {
            YamlConfiguration yaml = new YamlConfiguration();
            for (Map.Entry<String, JailData.JailLocation> entry : jails.entrySet()) {
                JailData.JailLocation loc = entry.getValue();
                String path = "jails." + loc.name();
                yaml.set(path + ".world", loc.world());
                yaml.set(path + ".x", loc.x());
                yaml.set(path + ".y", loc.y());
                yaml.set(path + ".z", loc.z());
                yaml.set(path + ".yaw", loc.yaw());
                yaml.set(path + ".pitch", loc.pitch());
            }
            yaml.save(jailsFile.toFile());
        } catch (IOException ignored) {
        }
    }

    private void loadJailed() {
        if (jailedFile == null || !jailedFile.toFile().exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(jailedFile.toFile());
        ConfigurationSection sec = yaml.getConfigurationSection("jailed");
        if (sec != null) {
            for (String uuidStr : sec.getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidStr);
                    String name = sec.getString(uuidStr + ".name", "Unknown");
                    String jailName = sec.getString(uuidStr + ".jail", "default");
                    long expireEpoch = sec.getLong(uuidStr + ".expireEpoch", -1L);
                    String reason = sec.getString(uuidStr + ".reason", "Moderation");
                    String pWorld = sec.getString(uuidStr + ".prevWorld", "world");
                    double pX = sec.getDouble(uuidStr + ".prevX");
                    double pY = sec.getDouble(uuidStr + ".prevY");
                    double pZ = sec.getDouble(uuidStr + ".prevZ");

                    jailedPlayers.put(uuid, new JailData.JailedRecord(uuidStr, name, jailName, expireEpoch, reason, pWorld, pX, pY, pZ));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
    }

    private void saveJailed() {
        if (jailedFile == null) return;
        try {
            YamlConfiguration yaml = new YamlConfiguration();
            for (Map.Entry<UUID, JailData.JailedRecord> entry : jailedPlayers.entrySet()) {
                JailData.JailedRecord rec = entry.getValue();
                String path = "jailed." + rec.uuid();
                yaml.set(path + ".name", rec.name());
                yaml.set(path + ".jail", rec.jailName());
                yaml.set(path + ".expireEpoch", rec.expireEpochMs());
                yaml.set(path + ".reason", rec.reason());
                yaml.set(path + ".prevWorld", rec.prevWorld());
                yaml.set(path + ".prevX", rec.prevX());
                yaml.set(path + ".prevY", rec.prevY());
                yaml.set(path + ".prevZ", rec.prevZ());
            }
            yaml.save(jailedFile.toFile());
        } catch (IOException ignored) {
        }
    }
}
