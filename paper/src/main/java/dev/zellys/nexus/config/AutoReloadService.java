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
package dev.zellys.nexus.config;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class AutoReloadService {

    private final ZellysNexus plugin;
    private final Map<Path, Long> lastTimestamps = new ConcurrentHashMap<>();
    private final AtomicBoolean reloading = new AtomicBoolean(false);
    private ScheduledTask task;

    public AutoReloadService(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    public synchronized void start() {
        stop();
        NexusConfig.AutoReloadSettings settings = plugin.config() != null && plugin.config().autoReload() != null
                ? plugin.config().autoReload()
                : new NexusConfig.AutoReloadSettings();

        if (!settings.enabled()) {
            return;
        }

        snapshotFiles();
        long intervalSeconds = Math.max(1, settings.checkIntervalSeconds());
        this.task = Bukkit.getAsyncScheduler().runAtFixedRate(plugin, t -> checkChanges(), intervalSeconds, intervalSeconds, TimeUnit.SECONDS);
    }

    public synchronized void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private List<Path> collectWatchFiles() {
        List<Path> files = new ArrayList<>();
        File dataDir = plugin.getDataFolder();
        if (!dataDir.exists()) {
            return files;
        }

        Path rootConfig = dataDir.toPath().resolve("config.yml");
        if (Files.exists(rootConfig)) {
            files.add(rootConfig);
        }

        Path modulesDir = dataDir.toPath().resolve("modules");
        if (Files.isDirectory(modulesDir)) {
            try (Stream<Path> stream = Files.walk(modulesDir)) {
                stream.filter(Files::isRegularFile)
                        .filter(p -> p.getFileName().toString().endsWith(".yml"))
                        .forEach(files::add);
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Error scanning modules directory for auto-reload", e);
            }
        }

        Path langDir = dataDir.toPath().resolve("lang");
        if (Files.isDirectory(langDir)) {
            try (Stream<Path> stream = Files.walk(langDir)) {
                stream.filter(Files::isRegularFile)
                        .filter(p -> p.getFileName().toString().startsWith("translations_") && p.getFileName().toString().endsWith(".yml"))
                        .forEach(files::add);
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Error scanning lang directory for auto-reload", e);
            }
        }

        return files;
    }

    private void snapshotFiles() {
        lastTimestamps.clear();
        for (Path p : collectWatchFiles()) {
            try {
                lastTimestamps.put(p, Files.getLastModifiedTime(p).toMillis());
            } catch (IOException e) {
                plugin.getLogger().log(Level.FINE, "Could not read modified time for " + p, e);
            }
        }
    }

    private void checkChanges() {
        if (reloading.get()) {
            return;
        }

        boolean changed = false;
        Map<Path, Long> current = new ConcurrentHashMap<>();
        List<Path> files = collectWatchFiles();
        for (Path p : files) {
            try {
                long mtime = Files.getLastModifiedTime(p).toMillis();
                current.put(p, mtime);
                Long prev = lastTimestamps.get(p);
                if (prev == null || mtime > prev) {
                    changed = true;
                }
            } catch (IOException e) {
                plugin.getLogger().log(Level.FINE, "Could not check file for auto-reload: " + p, e);
            }
        }

        if (changed || current.size() != lastTimestamps.size()) {
            lastTimestamps.clear();
            lastTimestamps.putAll(current);
            if (reloading.compareAndSet(false, true)) {
                Bukkit.getGlobalRegionScheduler().execute(plugin, () -> {
                    try {
                        plugin.reloadConfiguration();
                        NexusConfig.AutoReloadSettings settings = plugin.config() != null ? plugin.config().autoReload() : null;
                        if (settings != null && settings.notifyAdmins()) {
                            plugin.getLogger().info("[AutoReload] Nexus configuration reloaded automatically from disk changes.");
                            for (Player p : Bukkit.getOnlinePlayers()) {
                                if (p.hasPermission("zn.admin")) {
                                    p.sendMessage(Messages.of(plugin.translator(), TranslationKey.CMD_RELOAD_DONE));
                                }
                            }
                        }
                    } finally {
                        reloading.set(false);
                    }
                });
            }
        }
    }
}
