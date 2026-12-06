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
package dev.zellys.nexus.integration;

import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.thread.ThreadRouter;
import java.io.File;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class DiscordRelay {
    public static final Set<String> EVENTS = Set.of("bans", "kicks", "joins", "quits", "clans");

    public record Settings(boolean enabled, String channel, Set<String> events) {
        public static Settings load(@Nullable File file) {
            if (file == null || !file.isFile()) {
                return new Settings(false, "global", Set.of());
            }
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            java.util.HashSet<String> on = new java.util.HashSet<>();
            for (String event : EVENTS) {
                if (yaml.getBoolean("discordsrv.events." + event, !"quits".equals(event))) {
                    on.add(event);
                }
            }
            return new Settings(yaml.getBoolean("discordsrv.enabled", false),
                yaml.getString("discordsrv.channel", "global"), Set.copyOf(on));
        }

        public boolean wants(String event) {
            return enabled && events.contains(event);
        }
    }

    private static volatile ZellysNexus plugin;
    private static volatile Settings settings = new Settings(false, "global", Set.of());
    private static volatile Consumer<String> sink;

    private DiscordRelay() {
    }

    public static void enable(@NotNull ZellysNexus owner) {
        plugin = owner;
        reload();
        owner.onModuleReload("integrations", DiscordRelay::reload);
        owner.registerEvents("integrations", new Listener() {
            @EventHandler(priority = EventPriority.MONITOR)
            public void onJoin(PlayerJoinEvent event) {
                String name = event.getPlayer().getName();
                post("joins", event.getPlayer().hasPlayedBefore() ? TranslationKey.DISCORD_JOIN : TranslationKey.DISCORD_FIRST_JOIN, name);
            }

            @EventHandler(priority = EventPriority.MONITOR)
            public void onQuit(PlayerQuitEvent event) {
                post("quits", TranslationKey.DISCORD_QUIT, event.getPlayer().getName());
            }
        });
    }

    public static void disable() {
        plugin = null;
        sink = null;
        settings = new Settings(false, "global", Set.of());
    }

    public static void reload() {
        ZellysNexus owner = plugin;
        if (owner == null) {
            return;
        }
        settings = Settings.load(dev.zellys.nexus.config.ModuleLayout.configFile(owner.getDataFolder(), "integrations"));
        sink = settings.enabled() && owner.getServer().getPluginManager().isPluginEnabled("DiscordSRV")
            ? DiscordRelay::sendViaDiscordSrv : null;
        if (settings.enabled() && sink == null) {
            ConsoleLog.info(owner, TranslationKey.CONSOLE_DISCORD_IDLE);
        }
    }

    static void setSink(@Nullable Consumer<String> testSink, @NotNull Settings testSettings) {
        sink = testSink;
        settings = testSettings;
    }

    public static void post(@NotNull String event, @NotNull TranslationKey key, Object... args) {
        Consumer<String> target = sink;
        ZellysNexus owner = plugin;
        if (target == null || !settings.wants(event)) {
            return;
        }
        String text = owner != null ? owner.translator().get(key, args) : key.key();
        if (owner != null && owner.isEnabled()) {
            ThreadRouter.async(owner, () -> deliver(target, text));
        } else {
            deliver(target, text);
        }
    }

    public static void clan(@NotNull TranslationKey key, @Nullable UUID player, @NotNull String clan) {
        if (sink == null || !settings.wants("clans")) {
            return;
        }
        if (player == null) {
            post("clans", key, clan);
            return;
        }
        String name = Bukkit.getServer() == null ? null : Bukkit.getOfflinePlayer(player).getName();
        post("clans", key, name != null ? name : player.toString(), clan);
    }

    private static void deliver(Consumer<String> target, String text) {
        try {
            target.accept(text);
        } catch (RuntimeException e) {
            ZellysNexus owner = plugin;
            if (owner != null) {
                ConsoleLog.warning(owner, TranslationKey.CONSOLE_DISCORD_FAILED, e.getMessage());
            }
        }
    }

    private static void sendViaDiscordSrv(String text) {
        try {
            Class<?> main = Class.forName(ReflectionRegistry.DISCORDSRV);
            Object discord = main.getMethod("getPlugin").invoke(null);
            Object channel = main.getMethod("getDestinationTextChannelForGameChannelName", String.class)
                .invoke(discord, settings.channel());
            if (channel == null) {
                throw new IllegalStateException("DiscordSRV has no channel linked to '" + settings.channel() + "'");
            }
            Class<?> util = Class.forName(ReflectionRegistry.DISCORDSRV_UTIL);
            for (Method method : util.getMethods()) {
                if (method.getName().equals("sendMessage") && method.getParameterCount() == 2
                        && method.getParameterTypes()[1] == String.class
                        && method.getParameterTypes()[0].isInstance(channel)) {
                    method.invoke(null, channel, text);
                    return;
                }
            }
            throw new IllegalStateException("DiscordUtil.sendMessage(TextChannel, String) not found");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e.getClass().getSimpleName() + ": " + e.getMessage(), e);
        }
    }
}
