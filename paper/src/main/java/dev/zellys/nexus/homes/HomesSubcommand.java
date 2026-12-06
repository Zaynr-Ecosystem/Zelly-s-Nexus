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
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class HomesSubcommand implements SubcommandHandler {
    private final ZellysNexus plugin;
    private final HomesService service;

    public HomesSubcommand(ZellysNexus plugin, HomesService service) {
        this.plugin = plugin;
        this.service = service;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        Translator t = plugin.translator();

        if (args.length == 0) {
            if (sender instanceof Player player) {
                Map<String, HomeRecord> homes = service.getHomes(player.getUniqueId());
                if (homes.isEmpty()) {
                    Messages.send(player, t, TranslationKey.HOMES_LIST_EMPTY);
                    return;
                }
                if (homes.size() == 1) {
                    service.teleportToHome(player, homes.values().iterator().next());
                    return;
                }
                HomeRecord defHome = service.getHome(player.getUniqueId(), "home");
                if (defHome != null) {
                    service.teleportToHome(player, defHome);
                    return;
                }
                openMenu(player);
            } else {
                Messages.send(sender, t, TranslationKey.CMD_USAGE, "/zn homes [list|set <name>|del <name>|tp <name>]");
            }
            return;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "menu" -> {
                if (sender instanceof Player player) {
                    openMenu(player);
                } else {
                    Messages.send(sender, t, TranslationKey.CMD_PLAYER_ONLY);
                }
            }
            case "list" -> {
                if (!(sender instanceof Player player)) {
                    Messages.send(sender, t, TranslationKey.CMD_PLAYER_ONLY);
                    return;
                }
                Map<String, HomeRecord> homes = service.getHomes(player.getUniqueId());
                int max = service.getMaxHomes(player);
                if (homes.isEmpty()) {
                    Messages.send(player, t, TranslationKey.HOMES_LIST_EMPTY);
                } else {
                    String names = String.join(", ", homes.values().stream().map(HomeRecord::name).toList());
                    Messages.send(player, t, TranslationKey.HOMES_LIST_HEADER, homes.size(), max, names);
                }
            }
            case "set" -> {
                if (!(sender instanceof Player player)) {
                    Messages.send(sender, t, TranslationKey.CMD_PLAYER_ONLY);
                    return;
                }
                String name = args.length > 1 ? args[1].trim() : "home";
                if (!HomesService.isValidHomeName(name)) {
                    Messages.send(player, t, TranslationKey.HOMES_INVALID_NAME);
                    return;
                }
                boolean set = service.setHome(player, name);
                if (set) {
                    Messages.send(player, t, TranslationKey.HOMES_SET_SUCCESS, name);
                } else {
                    int max = service.getMaxHomes(player);
                    Messages.send(player, t, TranslationKey.HOMES_LIMIT_REACHED, service.getHomes(player.getUniqueId()).size(), max);
                }
            }
            case "del" -> {
                if (!(sender instanceof Player player)) {
                    Messages.send(sender, t, TranslationKey.CMD_PLAYER_ONLY);
                    return;
                }
                String name = args.length > 1 ? args[1].trim() : "home";
                boolean deleted = service.deleteHome(player.getUniqueId(), name);
                if (deleted) {
                    Messages.send(player, t, TranslationKey.HOMES_DEL_SUCCESS, name);
                } else {
                    Messages.send(player, t, TranslationKey.HOMES_NOT_FOUND, name);
                }
            }
            case "tp" -> {
                if (!(sender instanceof Player player)) {
                    Messages.send(sender, t, TranslationKey.CMD_PLAYER_ONLY);
                    return;
                }
                if (args.length > 2) {
                    visit(player, t, args[1], args[2]);
                    return;
                }
                String name = args.length > 1 ? args[1].trim() : "home";
                HomeRecord home = service.getHome(player.getUniqueId(), name);
                if (home != null) {
                    service.teleportToHome(player, home);
                } else {
                    Messages.send(player, t, TranslationKey.HOMES_NOT_FOUND, name);
                }
            }
            case "rename" -> {
                if (!(sender instanceof Player player)) {
                    Messages.send(sender, t, TranslationKey.CMD_PLAYER_ONLY);
                    return;
                }
                if (args.length < 3) {
                    Messages.send(player, t, TranslationKey.CMD_USAGE, "/zn homes rename <old> <new>");
                    return;
                }
                String oldName = args[1];
                String newName = args[2];
                if (!HomesService.isValidHomeName(newName)) {
                    Messages.send(player, t, TranslationKey.HOMES_INVALID_NAME);
                } else if (service.renameHome(player.getUniqueId(), oldName, newName)) {
                    Messages.send(player, t, TranslationKey.HOMES_RENAME_SUCCESS, oldName, newName);
                } else if (service.getHome(player.getUniqueId(), oldName) == null) {
                    Messages.send(player, t, TranslationKey.HOMES_NOT_FOUND, oldName);
                } else {
                    Messages.send(player, t, TranslationKey.HOMES_ALREADY_EXISTS, newName);
                }
            }
            case "public" -> {
                if (!(sender instanceof Player player)) {
                    Messages.send(sender, t, TranslationKey.CMD_PLAYER_ONLY);
                    return;
                }
                if (args.length < 3) {
                    Messages.send(player, t, TranslationKey.CMD_USAGE, "/zn homes public <name> <true|false>");
                    return;
                }
                String name = args[1];
                boolean isPub = Boolean.parseBoolean(args[2]);
                boolean toggled = service.setPublic(player.getUniqueId(), name, isPub);
                if (toggled) {
                    String stateWord = t.get(isPub ? TranslationKey.HOMES_PUBLIC : TranslationKey.HOMES_PRIVATE);
                    Messages.send(player, t, TranslationKey.HOMES_PUBLIC_TOGGLED, name, stateWord);
                } else {
                    Messages.send(player, t, TranslationKey.HOMES_NOT_FOUND, name);
                }
            }
            case "player" -> {
                if (!sender.hasPermission("zn.homes.admin")) {
                    Messages.send(sender, t, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length < 2) {
                    Messages.send(sender, t, TranslationKey.CMD_USAGE, "/zn homes player <target>");
                    return;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    Messages.send(sender, t, TranslationKey.CMD_UNKNOWN_SUB, args[1]);
                    return;
                }
                Map<String, HomeRecord> targetHomes = service.getHomes(target.getUniqueId());
                String names = String.join(", ", targetHomes.values().stream().map(HomeRecord::name).toList());
                Messages.send(sender, t, TranslationKey.HOMES_LIST_HEADER, targetHomes.size(), service.getMaxHomes(target), names);
            }
            default -> {
                // If arg0 matches a home name, teleport to it directly
                if (sender instanceof Player player) {
                    HomeRecord home = service.getHome(player.getUniqueId(), args[0]);
                    if (home != null) {
                        service.teleportToHome(player, home);
                        return;
                    }
                }
                Messages.send(sender, t, TranslationKey.CMD_UNKNOWN_SUB, sub);
            }
        }
    }

    /** /zn homes tp <player> <home>: only public homes of other players. */
    private void visit(Player player, Translator t, String ownerName, String name) {
        Player online = player.getServer().getPlayerExact(ownerName);
        org.bukkit.OfflinePlayer owner = online != null ? online : player.getServer().getOfflinePlayerIfCached(ownerName);
        HomeRecord home = owner != null ? service.publicHome(owner.getUniqueId(), name) : null;
        if (home != null) {
            service.teleportToHome(player, home);
        } else {
            Messages.send(player, t, TranslationKey.HOMES_NOT_PUBLIC, ownerName, name);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length == 1) {
            java.util.List<String> options = new java.util.ArrayList<>(List.of("list", "set", "del", "tp", "rename", "public", "menu"));
            if (source.getSender().hasPermission("zn.homes.admin")) {
                options.add("player");
            }
            if (source.getSender() instanceof Player player) {
                options.addAll(service.getHomes(player.getUniqueId()).values().stream().map(HomeRecord::name).toList());
            }
            return SubcommandHandler.matching(options, args, 0);
        }
        if (args.length == 2 && source.getSender() instanceof Player player) {
            if ("del".equalsIgnoreCase(args[0]) || "tp".equalsIgnoreCase(args[0]) || "rename".equalsIgnoreCase(args[0]) || "public".equalsIgnoreCase(args[0])) {
                return SubcommandHandler.matching(service.getHomes(player.getUniqueId()).values().stream().map(HomeRecord::name).toList(), args, 1);
            }
            if ("player".equalsIgnoreCase(args[0]) && player.hasPermission("zn.homes.admin")) {
                return SubcommandHandler.players(args, 1);
            }
        }
        if (args.length == 3 && "public".equalsIgnoreCase(args[0])) {
            return SubcommandHandler.matching(List.of("true", "false"), args, 2);
        }
        return List.of();
    }

    @Override
    public String permission() {
        return "zn.homes.use";
    }

    private void openMenu(Player player) {
        HomesDialog.show(plugin, player, service, DialogOrigin.NONE);
    }
}
