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
package dev.zellys.nexus.motd;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class MotdSubcommand implements SubcommandHandler {
    private final ZellysNexus plugin;
    private final MotdService service;

    public MotdSubcommand(ZellysNexus plugin, MotdService service) {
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
                Messages.send(sender, t, TranslationKey.MOTD_PREVIEW_HEADER);
                sender.sendMessage(service.buildMotdComponent());
                Messages.send(sender, t, TranslationKey.MOTD_MCTOOLS_LINK);
            }
            return;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "edit", "menu" -> {
                if (sender instanceof Player player) {
                    openMenu(player);
                } else {
                    Messages.send(sender, t, TranslationKey.CMD_PLAYER_ONLY);
                }
            }
            case "preview" -> {
                Messages.send(sender, t, TranslationKey.MOTD_PREVIEW_HEADER);
                sender.sendMessage(service.buildMotdComponent());
                Messages.send(sender, t, TranslationKey.MOTD_MCTOOLS_LINK);
            }
            case "reload" -> {
                service.loadConfig();
                Messages.send(sender, t, TranslationKey.MOTD_RELOADED);
            }
            case "setline" -> {
                if (args.length < 3) {
                    Messages.send(sender, t, TranslationKey.CMD_USAGE, "/zn motd setline <1|2> <text>");
                    return;
                }
                String lineIdx = args[1];
                String text = joinArgs(args, 2);
                if ("1".equals(lineIdx)) {
                    service.setLine1(text);
                    Messages.send(sender, t, TranslationKey.MOTD_LINE1_UPDATED);
                } else if ("2".equals(lineIdx)) {
                    service.setLine2(text);
                    Messages.send(sender, t, TranslationKey.MOTD_LINE2_UPDATED);
                } else {
                    Messages.send(sender, t, TranslationKey.CMD_USAGE, "/zn motd setline <1|2> <text>");
                }
            }
            case "preset" -> {
                if (args.length < 2) {
                    Messages.send(sender, t, TranslationKey.CMD_USAGE, "/zn motd preset <name>");
                    return;
                }
                String presetName = args[1];
                boolean applied = service.applyPreset(presetName);
                if (applied) {
                    Messages.send(sender, t, TranslationKey.MOTD_PRESET_APPLIED, presetName);
                } else {
                    Messages.send(sender, t, TranslationKey.MOTD_PRESET_UNKNOWN, presetName);
                }
            }
            case "icon" -> {
                if (args.length < 2) {
                    Messages.send(sender, t, TranslationKey.CMD_USAGE, "/zn motd icon <filename>");
                    return;
                }
                String iconName = args[1];
                boolean loaded = service.setIcon(iconName);
                if (loaded) {
                    Messages.send(sender, t, TranslationKey.MOTD_ICON_UPDATED, iconName);
                } else {
                    Messages.send(sender, t, TranslationKey.MOTD_ICON_NOT_FOUND, iconName);
                }
            }
            default -> Messages.send(sender, t, TranslationKey.CMD_UNKNOWN_SUB, sub);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length == 1) {
            return SubcommandHandler.matching(List.of("edit", "preview", "reload", "setline", "preset", "icon", "menu"), args, 0);
        }
        if (args.length == 2) {
            if ("setline".equalsIgnoreCase(args[0])) {
                return SubcommandHandler.matching(List.of("1", "2"), args, 1);
            }
            if ("preset".equalsIgnoreCase(args[0])) {
                return SubcommandHandler.matching(service.presets().keySet(), args, 1);
            }
            if ("icon".equalsIgnoreCase(args[0])) {
                return SubcommandHandler.matching(service.listAvailableIcons(), args, 1);
            }
        }
        return List.of();
    }

    @Override
    public String permission() {
        return "zn.admin.t3";
    }

    private void openMenu(Player player) {
        MotdDialog.show(plugin, player, service, DialogOrigin.NONE);
    }

    private String joinArgs(String[] args, int start) {
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < args.length; i++) {
            if (!sb.isEmpty()) sb.append(" ");
            sb.append(args[i]);
        }
        return sb.toString();
    }
}
