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
package dev.zellys.nexus.antibot;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.command.SubcommandHandler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.permissions.PermissionDefault;
import dev.zellys.nexus.config.ModulePaths;

final class AntibotListener implements Listener {
    private final Supplier<Translator> translators;
    private final AntibotService service;

    AntibotListener(Supplier<Translator> translators, AntibotService service) {
        this.translators = translators;
        this.service = service;
    }

    @EventHandler
    public void onServerPing(org.bukkit.event.server.ServerListPingEvent event) {
        String ip = event.getAddress() != null ? event.getAddress().getHostAddress() : "";
        service.recordPing(ip);
    }

    @EventHandler
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        Translator translator = translators.get();
        String ip = event.getAddress() != null ? event.getAddress().getHostAddress() : "";
        boolean wasPanic = service.isPanic();
        switch (service.check(event.getName(), ip)) {
            case PANIC -> {
                event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                        Messages.plain(translator, TranslationKey.ANTIBOT_KICKED_PANIC));
                if (!wasPanic && service.alertStaffOnAttack()) {
                    for (org.bukkit.entity.Player p : org.bukkit.Bukkit.getOnlinePlayers()) {
                        if (p.hasPermission(AntibotCommand.PERMISSION)) {
                            Messages.send(p, translator, TranslationKey.ANTIBOT_PANIC_ON);
                        }
                    }
                }
            }
            case BAD_NAME -> event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    Messages.plain(translator, TranslationKey.ANTIBOT_KICKED_NAME));
            case THROTTLED -> event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    Messages.plain(translator, TranslationKey.ANTIBOT_KICKED_THROTTLE));
            case BLACKLISTED -> event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    Messages.plain(translator, TranslationKey.ANTIBOT_KICKED_BLACKLIST));
            default -> {
            }
        }
    }
}

final class AntibotCommand implements SubcommandHandler {
    static final String PERMISSION = "zn.antibot.admin";
    private static final List<String> ACTIONS = List.of("menu", "status", "panic", "list", "add", "block", "remove", "unblock");
    private final dev.zellys.nexus.ZellysNexus plugin;
    private final Supplier<Translator> translators;
    private final AntibotService service;

    AntibotCommand(dev.zellys.nexus.ZellysNexus plugin, Supplier<Translator> translators, AntibotService service) {
        this.plugin = plugin;
        this.translators = translators;
        this.service = service;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator translator = translators.get();
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (source.getSender() instanceof org.bukkit.entity.Player player) {
                if (plugin != null) {
                    dev.zellys.nexus.menu.MenuOpener.openAntibotMenu(plugin, player, dev.zellys.nexus.dialog.DialogOrigin.ADMIN_MENU);
                } else {
                    Messages.send(source.getSender(), translator, TranslationKey.ANTIBOT_USAGE);
                }
                return;
            }
            Messages.send(source.getSender(), translator, TranslationKey.ANTIBOT_USAGE);
            return;
        }
        if (args[0].equalsIgnoreCase("list")) {
            if (service.blocked().isEmpty()) {
                Messages.send(source.getSender(), translator, TranslationKey.ANTIBOT_LIST_EMPTY);
                return;
            }
            for (String ip : service.blocked()) {
                Messages.send(source.getSender(), translator, TranslationKey.ANTIBOT_LIST_ENTRY, ip);
            }
            return;
        }
        if (args[0].equalsIgnoreCase("status")) {
            Messages.send(source.getSender(), translator, TranslationKey.ANTIBOT_STATUS,
                    service.connectionRate(), service.blockedCount(), service.isPanic());
            return;
        }
        if (args[0].equalsIgnoreCase("panic")) {
            if (args.length == 1) {
                boolean next = !service.isPanic();
                service.setPanic(next);
                Messages.send(source.getSender(), translator, next ? TranslationKey.ANTIBOT_PANIC_ON : TranslationKey.ANTIBOT_PANIC_OFF);
            } else if (args.length == 2) {
                boolean on = args[1].equalsIgnoreCase("on");
                service.setPanic(on);
                Messages.send(source.getSender(), translator, on ? TranslationKey.ANTIBOT_PANIC_ON : TranslationKey.ANTIBOT_PANIC_OFF);
            } else {
                Messages.send(source.getSender(), translator, TranslationKey.ANTIBOT_USAGE);
            }
            return;
        }
        if (args.length != 2) {
            Messages.send(source.getSender(), translator, TranslationKey.ANTIBOT_USAGE);
            return;
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        if (action.equals("add") || action.equals("block")) {
            Messages.send(source.getSender(), translator, TranslationKey.ANTIBOT_ADDED, args[1]);
            service.block(args[1]);
        } else if (action.equals("remove") || action.equals("unblock")) {
            Messages.send(source.getSender(), translator, TranslationKey.ANTIBOT_REMOVED, args[1]);
            service.unblock(args[1]);
        } else {
            Messages.send(source.getSender(), translator, TranslationKey.ANTIBOT_USAGE);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return SubcommandHandler.matching(ACTIONS, args.length == 0 ? new String[] {""} : args, 0);
        }
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "panic" -> SubcommandHandler.matching(List.of("on", "off"), args, 1);
            case "remove", "unblock" -> SubcommandHandler.matching(service.blocked(), args, 1);
            case "add", "block" -> SubcommandHandler.players(args, 1);
            default -> List.of();
        };
    }

    @Override
    public String permission() {
        return PERMISSION;
    }
}

public final class AntibotModule {
    private static volatile AntibotService currentService;
    private static volatile SubcommandHandler currentCommand;

    private AntibotModule() {
    }

    public static AntibotService getService() {
        return currentService;
    }

    public static SubcommandHandler getCommand() {
        return currentCommand;
    }

    public static long enable(ZellysNexus plugin, dev.zellys.nexus.command.ZnRootCommand znCommand, dev.zellys.nexus.config.NexusConfig.AntibotSettings settings) {
        long start = System.nanoTime();
        AntibotService service = new AntibotService(new YamlStore(ModulePaths.resolveDataFile(plugin.getDataFolder().toPath(), "antibot", "antibot.yml")), settings.windowSeconds(), settings.maxJoinsPerWindow());
        service.update(settings);
        currentService = service;
        plugin.onModuleReload("antibot", () -> service.update(plugin.config().antibot()));
        plugin.registerEvents("antibot", new AntibotListener(plugin::translator, service));
        AntibotCommand cmd = new AntibotCommand(plugin, plugin::translator, service);
        currentCommand = cmd;
        if (znCommand != null) {
            znCommand.registerHandler("antibot", null, cmd);
        }
        plugin.permission(AntibotCommand.PERMISSION, PermissionDefault.OP);
        plugin.permission("zn.antibot", PermissionDefault.OP, AntibotCommand.PERMISSION);
        return (System.nanoTime() - start) / 1_000_000;
    }
}
