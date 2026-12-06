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
package dev.zellys.nexus.tab;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.thread.ThreadRouter;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.command.SubcommandHandler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

final class TabListener implements Listener {
    private final TabService service;
    private final Set<UUID> disabled;

    TabListener(TabService service, Set<UUID> disabled) {
        this.service = service;
        this.disabled = disabled;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        org.bukkit.entity.Player player = event.getPlayer();
        if (!dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(player)) {
            service.hideUnauthed(player);
            return;
        }
        service.syncVisibilityFor(player);
        if (!disabled.contains(player.getUniqueId())) {
            service.apply(player);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        disabled.remove(event.getPlayer().getUniqueId());
        service.remove(event.getPlayer());
    }
}

final class TabSubcommand implements SubcommandHandler {
    static final String RELOAD_PERMISSION = "zn.admin.reload";
    private final ZellysNexus plugin;
    private final TabService service;
    private final Set<UUID> disabled;

    TabSubcommand(ZellysNexus plugin, TabService service, Set<UUID> disabled) {
        this.plugin = plugin;
        this.service = service;
        this.disabled = disabled;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator translator = plugin.translator();
        if (args.length > 0 && args[0].equalsIgnoreCase("placeholders")) {
            Messages.send(source.getSender(), translator, TranslationKey.TAB_PLACEHOLDERS_HEADER);
            HudPlaceholders.help(translator).forEach(line -> source.getSender().sendMessage(
                    Messages.prefixed(net.kyori.adventure.text.Component.text(line,
                            net.kyori.adventure.text.format.NamedTextColor.GRAY))));
            return;
        }
        if (!(source.getSender() instanceof org.bukkit.entity.Player player)) {
            return;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (plugin.dialogs() != null && plugin.dialogs().useDialogs()) {
                dev.zellys.nexus.dialog.TabDialog.show(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU);
                return;
            }
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }
        String sub = args[0].toLowerCase();
        switch (sub) {
            case "info":
                int teams = plugin.getServer().getScoreboardManager().getMainScoreboard().getTeams().size();
                int online = plugin.getServer().getOnlinePlayers().size();
                Messages.send(player, translator, TranslationKey.TAB_INFO, String.valueOf(teams), String.valueOf(online));
                break;
            case "reload":
                if (!player.hasPermission(RELOAD_PERMISSION)) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                service.clear();
                for (org.bukkit.entity.Player p : plugin.getServer().getOnlinePlayers()) {
                    if (!disabled.contains(p.getUniqueId())) {
                        ThreadRouter.owner(plugin, p, () -> service.apply(p));
                    }
                }
                Messages.send(player, translator, TranslationKey.TAB_RELOADED);
                break;
            case "toggle":
                if (disabled.contains(player.getUniqueId())) {
                    disabled.remove(player.getUniqueId());
                    service.apply(player);
                    Messages.send(player, translator, TranslationKey.TAB_TOGGLE_ON);
                } else {
                    disabled.add(player.getUniqueId());
                    service.remove(player);
                    Messages.send(player, translator, TranslationKey.TAB_TOGGLE_OFF);
                }
                break;
            case "bossbar":
                if (!player.hasPermission(RELOAD_PERMISSION)) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.TAB_USAGE);
                    return;
                }
                String text = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
                service.broadcastBossBar(dev.zellys.nexus.text.TextFormat.parse(text));
                break;
            default:
                Messages.send(player, translator, TranslationKey.TAB_USAGE);
                break;
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            List<String> visible = source.getSender().hasPermission(RELOAD_PERMISSION)
                    ? List.of("menu", "info", "placeholders", "reload", "toggle", "bossbar")
                    : List.of("menu", "info", "placeholders", "toggle");
            return SubcommandHandler.matching(visible, args.length == 0 ? new String[] {""} : args, 0);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("toggle")) {
            return SubcommandHandler.matching(List.of("on", "off"), args, 1);
        }
        return List.of();
    }

    @Override
    public boolean allowConsole() {
        return false;
    }
}

public final class TabModule {
    private static io.papermc.paper.threadedregions.scheduler.ScheduledTask refreshTask;

    private TabModule() {
    }

    private static volatile HudService activeHud;

    private static void startHud(HudService hud, java.io.File file) {
        activeHud = hud;
        hud.start(HudService.Settings.load(file));
    }

    public static synchronized void disableHud() {
        HudService hud = activeHud;
        activeHud = null;
        if (hud != null) {
            hud.shutdown();
        }
    }

    public static synchronized void disable() {
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
    }

    private static synchronized void scheduleRefresh(ZellysNexus plugin, TabService service, Set<UUID> disabled, dev.zellys.nexus.config.NexusConfig.TabSettings settings) {
        disable();
        if (settings != null && settings.tablistEnabled() && settings.updateIntervalTicks() > 0) {
            long interval = Math.max(1, settings.updateIntervalTicks());
            try {
                refreshTask = plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
                    for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
                        if (!disabled.contains(player.getUniqueId()) && dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(player)) {
                            ThreadRouter.owner(plugin, player, () -> service.apply(player));
                        }
                    }
                }, interval, interval);
            } catch (Exception e) {
                refreshTask = null;
            }
        }
    }

    public static TabService enable(ZellysNexus plugin, dev.zellys.nexus.command.ZnRootCommand znCommand, dev.zellys.nexus.config.NexusConfig.TabSettings settings) {
        TabService service = new TabService(plugin, plugin.getPluginMeta().getVersion(), settings);
        Set<UUID> disabled = service.disabledPlayers();
        plugin.registerEvents("tab", new TabListener(service, disabled));
        scheduleRefresh(plugin, service, disabled, settings);
        java.io.File hudFile = dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), "tab");
        HudService hud = new HudService(plugin, HudService.Settings.load(hudFile));
        startHud(hud, hudFile);
        plugin.registerEvents("tab", new org.bukkit.event.Listener() {
            @org.bukkit.event.EventHandler
            public void onQuit(org.bukkit.event.player.PlayerQuitEvent event) {
                hud.remove(event.getPlayer());
            }
        });
        plugin.onModuleReload("tab", () -> {
            dev.zellys.nexus.config.NexusConfig.TabSettings updated = plugin.config().tab();
            service.update(updated);
            scheduleRefresh(plugin, service, disabled, updated);
            startHud(hud, hudFile);
        });
        plugin.onReload(() -> {
            for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
                if (!disabled.contains(player.getUniqueId()) && dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(player)) {
                    service.apply(player);
                }
            }
        });
        for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
            if (!disabled.contains(player.getUniqueId()) && dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(player)) {
                ThreadRouter.owner(plugin, player, () -> service.apply(player));
            }
        }
        if (znCommand != null) {
            TabSubcommand cmd = new TabSubcommand(plugin, service, disabled);
            znCommand.registerHandler("tab", null, cmd);
            znCommand.registerHandler("sidebar", null, new SidebarCommand(plugin, hud));
        }
        plugin.permission(TabSubcommand.RELOAD_PERMISSION, org.bukkit.permissions.PermissionDefault.OP);
        plugin.permission(SidebarCommand.PERMISSION, org.bukkit.permissions.PermissionDefault.TRUE);
        return service;
    }
}
