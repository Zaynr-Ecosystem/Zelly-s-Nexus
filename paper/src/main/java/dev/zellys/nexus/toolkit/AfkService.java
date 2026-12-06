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
package dev.zellys.nexus.toolkit;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.event.player.AsyncChatEvent;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.io.File;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.Nullable;

public final class AfkService implements Listener {
    public record Settings(int autoMinutes, boolean broadcast, int nickMaxLength, boolean mailNotify) {
        public static Settings load(@Nullable File file) {
            if (file == null || !file.isFile()) {
                return new Settings(5, true, 16, true);
            }
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            return new Settings(Math.max(0, yaml.getInt("afk.auto-minutes", 5)),
                yaml.getBoolean("afk.broadcast", true),
                Math.max(3, Math.min(32, yaml.getInt("nick.max-length", 16))),
                yaml.getBoolean("mail.notify-on-join", true));
        }
    }

    private final ZellysNexus plugin;
    private final ToolkitData data;
    private final Map<UUID, Long> lastActivity = new ConcurrentHashMap<>();
    private volatile Settings settings;
    private ScheduledTask task;

    public AfkService(ZellysNexus plugin, ToolkitData data, Settings settings) {
        this.plugin = plugin;
        this.data = data;
        this.settings = settings;
    }

    public Settings settings() {
        return settings;
    }

    public void update(Settings updated) {
        this.settings = updated;
    }

    public void start() {
        task = plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(plugin, t -> checkIdle(System.currentTimeMillis()), 200L, 200L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public boolean isAfk(UUID id) {
        return data.afk.contains(id);
    }

    public void setAfk(Player player, boolean afk) {
        boolean changed = afk ? data.afk.add(player.getUniqueId()) : data.afk.remove(player.getUniqueId());
        if (!changed) {
            return;
        }
        if (!afk) {
            lastActivity.put(player.getUniqueId(), System.currentTimeMillis());
        }
        TranslationKey key = afk ? TranslationKey.AFK_BROADCAST_ON : TranslationKey.AFK_BROADCAST_OFF;
        if (settings.broadcast()) {
            for (Player online : plugin.getServer().getOnlinePlayers()) {
                Messages.send(online, plugin.translator(), key, player.getName());
            }
        } else {
            Messages.send(player, plugin.translator(), key, player.getName());
        }
    }

    void checkIdle(long now) {
        int minutes = settings.autoMinutes();
        if (minutes <= 0) {
            return;
        }
        long limit = TimeUnit.MINUTES.toMillis(minutes);
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            long last = lastActivity.computeIfAbsent(player.getUniqueId(), k -> now);
            if (now - last >= limit && !isAfk(player.getUniqueId()) && !player.hasPermission("zn.toolkit.afk.exempt")) {
                player.getScheduler().run(plugin, t -> {
                    if (!isAfk(player.getUniqueId())) {
                        setAfk(player, true);
                        Messages.send(player, plugin.translator(), TranslationKey.AFK_AUTO, minutes);
                    }
                }, null);
            }
        }
    }

    private void active(Player player) {
        lastActivity.put(player.getUniqueId(), System.currentTimeMillis());
        if (isAfk(player.getUniqueId())) {
            player.getScheduler().run(plugin, t -> setAfk(player, false), null);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.hasChangedBlock() || event.hasChangedOrientation()) {
            active(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        active(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        String message = event.getMessage().toLowerCase(java.util.Locale.ROOT);
        if (!message.matches("^/(zn )?(toolkit )?afk( .*)?$")) {
            active(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInteract(PlayerInteractEvent event) {
        active(event.getPlayer());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        lastActivity.put(player.getUniqueId(), System.currentTimeMillis());
        String nick = data.nicknames.get(player.getUniqueId());
        if (nick != null) {
            player.displayName(net.kyori.adventure.text.Component.text(nick));
        }
        int unread = data.mail.getOrDefault(player.getUniqueId(), java.util.List.of()).size();
        if (settings.mailNotify() && unread > 0) {
            Messages.send(player, plugin.translator(), TranslationKey.MAIL_UNREAD, unread);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastActivity.remove(event.getPlayer().getUniqueId());
        data.afk.remove(event.getPlayer().getUniqueId());
    }
}
