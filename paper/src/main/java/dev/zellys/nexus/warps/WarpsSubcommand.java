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
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class WarpsSubcommand implements SubcommandHandler {
    private final ZellysNexus plugin;
    private final WarpsService service;

    public WarpsSubcommand(ZellysNexus plugin, WarpsService service) {
        this.plugin = plugin;
        this.service = service;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        Translator t = plugin.translator();

        if (args.length == 0) {
            if (sender instanceof Player player) {
                openMenu(player);
            } else {
                Messages.send(sender, t, TranslationKey.CMD_USAGE, "/zn warps [list|tp <name>|set <name>|del <name>]");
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
                Map<String, WarpRecord> warps = service.getAllWarps();
                if (warps.isEmpty()) {
                    Messages.send(sender, t, TranslationKey.WARPS_LIST_EMPTY);
                } else {
                    String names = String.join(", ", warps.values().stream().map(WarpRecord::name).toList());
                    Messages.send(sender, t, TranslationKey.WARPS_LIST_HEADER, warps.size(), names);
                }
            }
            case "set" -> {
                if (!sender.hasPermission("zn.warps.admin")) {
                    Messages.send(sender, t, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (!(sender instanceof Player player)) {
                    Messages.send(sender, t, TranslationKey.CMD_PLAYER_ONLY);
                    return;
                }
                if (args.length < 2) {
                    Messages.send(sender, t, TranslationKey.CMD_USAGE, "/zn warps set <name>");
                    return;
                }
                String name = args[1].trim();
                service.addWarp(name, player.getLocation());
                Messages.send(sender, t, TranslationKey.WARPS_SET_SUCCESS, name);
            }
            case "del" -> {
                if (!sender.hasPermission("zn.warps.admin")) {
                    Messages.send(sender, t, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length < 2) {
                    Messages.send(sender, t, TranslationKey.CMD_USAGE, "/zn warps del <name>");
                    return;
                }
                String name = args[1].trim();
                boolean deleted = service.deleteWarp(name);
                if (deleted) {
                    Messages.send(sender, t, TranslationKey.WARPS_DEL_SUCCESS, name);
                } else {
                    Messages.send(sender, t, TranslationKey.WARPS_NOT_FOUND, name);
                }
            }
            case "tp" -> {
                if (!(sender instanceof Player player)) {
                    Messages.send(sender, t, TranslationKey.CMD_PLAYER_ONLY);
                    return;
                }
                if (args.length < 2) {
                    Messages.send(sender, t, TranslationKey.CMD_USAGE, "/zn warps tp <name>");
                    return;
                }
                String name = args[1].trim();
                WarpRecord warp = service.getWarp(name);
                if (warp == null) {
                    Messages.send(player, t, TranslationKey.WARPS_NOT_FOUND, name);
                    return;
                }
                if (!service.canAccessWarp(player, warp.name())) {
                    Messages.send(player, t, TranslationKey.WARPS_NO_PERMISSION, warp.name());
                    return;
                }
                service.teleportToWarp(player, warp);
            }
            case "info" -> {
                if (args.length < 2) {
                    Messages.send(sender, t, TranslationKey.CMD_USAGE, "/zn warps info <name>");
                    return;
                }
                String name = args[1].trim();
                WarpRecord warp = service.getWarp(name);
                if (warp == null) {
                    Messages.send(sender, t, TranslationKey.WARPS_NOT_FOUND, name);
                    return;
                }
                String loc = String.format("world=%s, x=%.1f, y=%.1f, z=%.1f", warp.world(), warp.x(), warp.y(), warp.z());
                Messages.send(sender, t, TranslationKey.TOOLKIT_WARP_INFO, warp.name(), loc);
            }
            case "holograms" -> {
                if (!sender.hasPermission("zn.warps.admin")) {
                    Messages.send(sender, t, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                Boolean wanted = args.length >= 2 ? dev.zellys.nexus.config.ModuleFlags.parse(args[1]) : null;
                if (args.length >= 2 && wanted == null) {
                    Messages.send(sender, t, TranslationKey.CMD_USAGE, "/zn warps holograms [on|off]");
                    return;
                }
                if (wanted != null && !dev.zellys.nexus.config.ModuleFlags.set(plugin, "warps", "holograms.enabled", wanted)) {
                    Messages.send(sender, t, TranslationKey.CMD_CONFIG_SAVE_FAILED);
                    return;
                }
                boolean on = dev.zellys.nexus.config.ModuleFlags.get(plugin, "warps", "holograms.enabled", false);
                Messages.send(sender, t, TranslationKey.WARPS_HOLOGRAMS_STATUS, t.get(on ? TranslationKey.STATUS_ON : TranslationKey.STATUS_OFF));
            }
            case "rename" -> {
                if (!sender.hasPermission("zn.warps.admin")) {
                    Messages.send(sender, t, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length < 3) {
                    Messages.send(sender, t, TranslationKey.CMD_USAGE, "/zn warps rename <old> <new>");
                    return;
                }
                String oldName = args[1];
                String newName = args[2];
                boolean renamed = service.renameWarp(oldName, newName);
                if (renamed) {
                    Messages.send(sender, t, TranslationKey.WARPS_RENAME_SUCCESS, oldName, newName);
                } else {
                    Messages.send(sender, t, TranslationKey.WARPS_NOT_FOUND, oldName);
                }
            }
            default -> {
                // If arg0 is a warp name, teleport directly
                if (sender instanceof Player player) {
                    WarpRecord warp = service.getWarp(args[0]);
                    if (warp != null) {
                        if (!service.canAccessWarp(player, warp.name())) {
                            Messages.send(player, t, TranslationKey.WARPS_NO_PERMISSION, warp.name());
                            return;
                        }
                        service.teleportToWarp(player, warp);
                        return;
                    }
                }
                Messages.send(sender, t, TranslationKey.CMD_UNKNOWN_SUB, sub);
            }
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length == 1) {
            java.util.List<String> options = new java.util.ArrayList<>(List.of("list", "tp", "menu", "info"));
            if (source.getSender().hasPermission("zn.warps.admin")) {
                options.addAll(List.of("set", "del", "rename", "holograms"));
            }
            options.addAll(service.getAllWarps().keySet());
            return SubcommandHandler.matching(options, args, 0);
        }
        if (args.length == 2 && "holograms".equalsIgnoreCase(args[0]) && source.getSender().hasPermission("zn.warps.admin")) {
            return SubcommandHandler.matching(List.of("on", "off"), args, 1);
        }
        if (args.length == 2 && ("tp".equalsIgnoreCase(args[0]) || "info".equalsIgnoreCase(args[0])
                || (source.getSender().hasPermission("zn.warps.admin") && ("del".equalsIgnoreCase(args[0]) || "rename".equalsIgnoreCase(args[0]))))) {
            return SubcommandHandler.matching(service.getAllWarps().keySet(), args, 1);
        }
        return List.of();
    }

    @Override
    public String permission() {
        return "zn.warps.use";
    }

    private void openMenu(Player player) {
        WarpsDialog.show(plugin, player, service, DialogOrigin.NONE);
    }
}
