/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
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
                sender.sendMessage(Messages.of(t, TranslationKey.MOTD_PREVIEW_HEADER));
                sender.sendMessage(service.buildMotdComponent());
                sender.sendMessage(Messages.of(t, TranslationKey.MOTD_MCTOOLS_LINK));
            }
            return;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "edit", "menu" -> {
                if (sender instanceof Player player) {
                    openMenu(player);
                } else {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_PLAYER_ONLY));
                }
            }
            case "preview" -> {
                sender.sendMessage(Messages.of(t, TranslationKey.MOTD_PREVIEW_HEADER));
                sender.sendMessage(service.buildMotdComponent());
                sender.sendMessage(Messages.of(t, TranslationKey.MOTD_MCTOOLS_LINK));
            }
            case "reload" -> {
                service.loadConfig();
                sender.sendMessage(Messages.of(t, TranslationKey.MOTD_RELOADED));
            }
            case "setline" -> {
                if (args.length < 3) {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_USAGE, "/zn motd setline <1|2> <text>"));
                    return;
                }
                String lineIdx = args[1];
                String text = joinArgs(args, 2);
                if ("1".equals(lineIdx)) {
                    service.setLine1(text);
                    sender.sendMessage(Messages.of(t, TranslationKey.MOTD_LINE1_UPDATED));
                } else if ("2".equals(lineIdx)) {
                    service.setLine2(text);
                    sender.sendMessage(Messages.of(t, TranslationKey.MOTD_LINE2_UPDATED));
                } else {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_USAGE, "/zn motd setline <1|2> <text>"));
                }
            }
            case "preset" -> {
                if (args.length < 2) {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_USAGE, "/zn motd preset <name>"));
                    return;
                }
                String presetName = args[1];
                boolean applied = service.applyPreset(presetName);
                if (applied) {
                    sender.sendMessage(Messages.of(t, TranslationKey.MOTD_PRESET_APPLIED, presetName));
                } else {
                    sender.sendMessage(Messages.of(t, TranslationKey.MOTD_PRESET_UNKNOWN, presetName));
                }
            }
            case "icon" -> {
                if (args.length < 2) {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_USAGE, "/zn motd icon <filename>"));
                    return;
                }
                String iconName = args[1];
                boolean loaded = service.setIcon(iconName);
                if (loaded) {
                    sender.sendMessage(Messages.of(t, TranslationKey.MOTD_ICON_UPDATED, iconName));
                } else {
                    sender.sendMessage(Messages.of(t, TranslationKey.MOTD_ICON_NOT_FOUND, iconName));
                }
            }
            default -> sender.sendMessage(Messages.of(t, TranslationKey.CMD_UNKNOWN_SUB, sub));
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
