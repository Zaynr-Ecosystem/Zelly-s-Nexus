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

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.config.ModulePaths;
import dev.zellys.nexus.teleport.TeleportFeedback;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.thread.ThreadRouter;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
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
    private final Map<UUID, Long> lastTeleportTime = new ConcurrentHashMap<>();

    private int defaultMaxHomes = 3;
    private int warmupSeconds = 3;
    private int cooldownSeconds = 0;
    private boolean cancelOnMove = true;
    private boolean cancelOnDamage = true;

    public HomesService(ZellysNexus plugin) {
        this.plugin = plugin;
        Path dataFolder = plugin != null ? plugin.getDataFolder().toPath() : Path.of(".");
        this.homesFile = ModulePaths.resolveDataFile(dataFolder, "homes", "homes.yml");
        loadConfig();
        loadHomes();
    }

    public void loadConfig() {
        if (plugin == null || plugin.getDataFolder() == null) return;
        File configFile = new File(new File(plugin.getDataFolder(), "modules/homes"), "config.yml");
        if (configFile.exists()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(configFile);
            this.defaultMaxHomes = yaml.getInt("default-max-homes", 3);
            this.warmupSeconds = yaml.getInt("warmup-seconds", 3);
            this.cooldownSeconds = yaml.getInt("cooldown-seconds", 5);
            this.cancelOnMove = yaml.getBoolean("cancel-on-move", true);
            this.cancelOnDamage = yaml.getBoolean("cancel-on-damage", true);
        }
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
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return max;
    }

    public boolean setHome(Player player, String name) {
        if (player == null || name == null || name.isBlank()) return false;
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
        return true;
    }

    public boolean deleteHome(UUID uuid, String name) {
        if (uuid == null || name == null) return false;
        String key = name.trim().toLowerCase(Locale.ROOT);
        Map<String, HomeRecord> map = playerHomes.get(uuid);
        if (map == null) return false;
        HomeRecord removed = map.remove(key);
        if (removed != null) {
            saveHomes();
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
            player.sendMessage(Messages.of(plugin.translator(), TranslationKey.HOMES_NOT_FOUND, home.name()));
            return;
        }

        boolean bypassCooldown = player.hasPermission("zn.homes.bypass.cooldown");
        if (cooldownSeconds > 0 && !bypassCooldown) {
            long readyAt = lastTeleportTime.getOrDefault(player.getUniqueId(), 0L) + cooldownSeconds * 1000L;
            long now = System.currentTimeMillis();
            if (now < readyAt) {
                long remaining = (readyAt - now + 999L) / 1000L;
                player.sendMessage(Messages.of(plugin.translator(), TranslationKey.HOMES_COOLDOWN, remaining));
                return;
            }
        }

        boolean bypassWarmup = player.hasPermission("zn.homes.bypass.warmup");
        if (warmupSeconds <= 0 || bypassWarmup) {
            ThreadRouter.owner(plugin, player, () -> arrive(player, target, home));
            return;
        }

        player.sendMessage(Messages.of(plugin.translator(), TranslationKey.HOMES_TELEPORTING, home.name(), warmupSeconds));
        TeleportFeedback.warmup(plugin, player, warmupSeconds, cancelOnMove, cancelOnDamage,
                () -> player.sendMessage(Messages.of(plugin.translator(), TranslationKey.HOMES_TELEPORT_CANCELLED)),
                () -> arrive(player, target, home));
    }

    private void arrive(Player player, Location target, HomeRecord home) {
        player.teleportAsync(target).thenAccept(ok -> TeleportFeedback.arrive(plugin, target));
        lastTeleportTime.put(player.getUniqueId(), System.currentTimeMillis());
        player.sendMessage(Messages.of(plugin.translator(), TranslationKey.HOMES_TELEPORT_SUCCESS, home.name()));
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
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
    }

    private void saveHomes() {
        if (homesFile == null) return;
        try {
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
            Path tmp = homesFile.resolveSibling(homesFile.getFileName() + ".tmp");
            yaml.save(tmp.toFile());
            Files.move(tmp, homesFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ignored) {
        }
    }
}
