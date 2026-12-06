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
import dev.zellys.nexus.config.ModulePaths;
import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.thread.AsyncFileWriter;
import dev.zellys.nexus.teleport.SafeLanding;
import dev.zellys.nexus.teleport.TeleportFeedback;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.thread.ThreadRouter;
import java.io.File;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class WarpsService {
    private final ZellysNexus plugin;
    private final Map<String, WarpRecord> warps = new HashMap<>();
    private final Path warpsFile;
    private final AsyncFileWriter writer;

    private int warmupSeconds = 3;
    private boolean cancelOnMove = true;
    private boolean cancelOnDamage = true;
    private boolean perWarpPermission = false;

    public WarpsService(ZellysNexus plugin) {
        this.plugin = plugin;
        Path dataFolder = plugin != null ? plugin.getDataFolder().toPath() : Path.of(".");
        this.warpsFile = ModulePaths.resolveDataFile(dataFolder, "warps", "warps.yml");
        this.writer = new AsyncFileWriter(warpsFile, (path, e) -> ConsoleLog.warning(plugin, TranslationKey.CONSOLE_FILE_WRITE_FAILED, path, e.getMessage()), AsyncFileWriter.on(plugin));
        loadConfig();
        loadWarps();
    }

    public void loadConfig() {
        if (plugin == null || plugin.getDataFolder() == null) return;
        File configFile = dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), "warps");
        if (configFile.exists()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(configFile);
            this.warmupSeconds = yaml.getInt("warmup-seconds", 3);
            this.cancelOnMove = yaml.getBoolean("cancel-on-move", true);
            this.cancelOnDamage = yaml.getBoolean("cancel-on-damage", true);
            this.perWarpPermission = yaml.getBoolean("per-warp-permission", false);
        }
    }

    public boolean addWarp(String name, Location loc) {
        if (name == null || loc == null) return false;
        dev.zellys.nexus.auth.AuthWorldManager awm = dev.zellys.nexus.auth.AuthModule.worldManager();
        if (awm != null && awm.isAuthWorld(loc.getWorld())) return false;
        String key = name.trim().toLowerCase(Locale.ROOT);
        warps.put(key, WarpRecord.fromBukkitLocation(name.trim(), loc));
        saveWarps();
        dev.zellys.nexus.integration.ClientModBridge.broadcastHubData();
        return true;
    }

    public int importWarps(java.util.Collection<WarpRecord> records) {
        int added = 0;
        for (WarpRecord record : records) {
            if (warps.putIfAbsent(record.name().trim().toLowerCase(Locale.ROOT), record) == null) {
                added++;
            }
        }
        if (added > 0) {
            saveWarps();
        }
        return added;
    }

    public boolean deleteWarp(String name) {
        if (name == null) return false;
        String key = name.trim().toLowerCase(Locale.ROOT);
        WarpRecord removed = warps.remove(key);
        if (removed != null) {
            saveWarps();
            dev.zellys.nexus.integration.ClientModBridge.broadcastHubData();
            return true;
        }
        return false;
    }

    public boolean renameWarp(String oldName, String newName) {
        if (oldName == null || newName == null || newName.isBlank()) return false;
        String oldKey = oldName.trim().toLowerCase(Locale.ROOT);
        String newKey = newName.trim().toLowerCase(Locale.ROOT);
        if (!warps.containsKey(oldKey) || warps.containsKey(newKey)) return false;

        WarpRecord record = warps.remove(oldKey);
        warps.put(newKey, record.withName(newName.trim()));
        saveWarps();
        dev.zellys.nexus.integration.ClientModBridge.broadcastHubData();
        return true;
    }

    public WarpRecord getWarp(String name) {
        if (name == null) return null;
        return warps.get(name.trim().toLowerCase(Locale.ROOT));
    }

    public Map<String, WarpRecord> getAllWarps() {
        return Collections.unmodifiableMap(warps);
    }

    public boolean canAccessWarp(Player player, String warpName) {
        if (player == null || warpName == null) return false;
        if (player.hasPermission("zn.warps.admin")) return true;
        if (!perWarpPermission) return player.hasPermission("zn.warps.use");
        return player.hasPermission("zn.warps." + warpName.toLowerCase(Locale.ROOT));
    }

    public void teleportToWarp(Player player, WarpRecord warp) {
        if (player == null || warp == null) return;
        Location target = warp.toBukkitLocation();
        if (target == null) {
            Messages.send(player, plugin.translator(), TranslationKey.WARPS_NOT_FOUND, warp.name());
            return;
        }

        Runnable go = () -> {
            SafeLanding.teleport(plugin, player, target, ok -> {
                if (Boolean.TRUE.equals(ok)) {
                    TeleportFeedback.arrive(plugin, target);
                    ThreadRouter.owner(plugin, player, () -> Messages.send(player, plugin.translator(), TranslationKey.WARPS_TELEPORT_SUCCESS, warp.name()));
                }
            });
        };
        boolean bypassWarmup = player.hasPermission("zn.warps.bypass.warmup");
        if (warmupSeconds <= 0 || bypassWarmup) {
            ThreadRouter.owner(plugin, player, go);
            return;
        }

        Messages.send(player, plugin.translator(), TranslationKey.WARPS_TELEPORTING, warp.name(), warmupSeconds);
        TeleportFeedback.warmup(plugin, player, warmupSeconds, cancelOnMove, cancelOnDamage,
                () -> Messages.send(player, plugin.translator(), TranslationKey.WARPS_TELEPORT_CANCELLED), go);
    }
    public boolean perWarpPermission() {
        return perWarpPermission;
    }

    private void loadWarps() {
        if (warpsFile == null || !warpsFile.toFile().exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(warpsFile.toFile());
        ConfigurationSection sec = yaml.getConfigurationSection("warps");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                String name = sec.getString(key + ".name", key);
                String world = sec.getString(key + ".world", "world");
                double x = sec.getDouble(key + ".x");
                double y = sec.getDouble(key + ".y");
                double z = sec.getDouble(key + ".z");
                float yaw = (float) sec.getDouble(key + ".yaw", 0.0);
                float pitch = (float) sec.getDouble(key + ".pitch", 0.0);
                warps.put(key.toLowerCase(Locale.ROOT), new WarpRecord(name, world, x, y, z, yaw, pitch));
            }
        }
    }

    private void saveWarps() {
        if (warpsFile == null) return;
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<String, WarpRecord> entry : warps.entrySet()) {
            WarpRecord w = entry.getValue();
            String path = "warps." + entry.getKey();
            yaml.set(path + ".name", w.name());
            yaml.set(path + ".world", w.world());
            yaml.set(path + ".x", w.x());
            yaml.set(path + ".y", w.y());
            yaml.set(path + ".z", w.z());
            yaml.set(path + ".yaw", w.yaw());
            yaml.set(path + ".pitch", w.pitch());
        }
        writer.write(yaml.saveToString());
    }

    /** Writes any pending change now; called when the module or the plugin shuts down. */
    public void flush() {
        writer.flush();
    }
}
