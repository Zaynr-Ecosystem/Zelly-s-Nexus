/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.whitelist;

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

public final class WhitelistSubcommand implements SubcommandHandler {
    private final ZellysNexus plugin;
    private final WhitelistService service;

    public WhitelistSubcommand(ZellysNexus plugin, WhitelistService service) {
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
                List<String> players = service.getWhitelistedPlayerNames();
                sender.sendMessage(Messages.of(t, TranslationKey.WHITELIST_LIST_HEADER, players.size(), String.join(", ", players)));
            }
            return;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "menu" -> {
                if (sender instanceof Player player) {
                    openMenu(player);
                } else {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_PLAYER_ONLY));
                }
            }
            case "on" -> {
                if (service.isWhitelistEnabled()) {
                    sender.sendMessage(Messages.of(t, TranslationKey.WHITELIST_ALREADY_ENABLED));
                } else {
                    service.setWhitelistEnabled(true);
                    sender.sendMessage(Messages.of(t, TranslationKey.WHITELIST_ENABLED));
                }
            }
            case "off" -> {
                if (!service.isWhitelistEnabled()) {
                    sender.sendMessage(Messages.of(t, TranslationKey.WHITELIST_ALREADY_DISABLED));
                } else {
                    service.setWhitelistEnabled(false);
                    sender.sendMessage(Messages.of(t, TranslationKey.WHITELIST_DISABLED));
                }
            }
            case "add" -> {
                if (args.length < 2) {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_USAGE, "/zn whitelist add <player>"));
                    return;
                }
                String name = args[1].trim();
                boolean added = service.addPlayer(name);
                if (added) {
                    sender.sendMessage(Messages.of(t, TranslationKey.WHITELIST_ADDED, name));
                } else {
                    sender.sendMessage(Messages.of(t, TranslationKey.WHITELIST_ALREADY_ADDED, name));
                }
            }
            case "remove" -> {
                if (args.length < 2) {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_USAGE, "/zn whitelist remove <player>"));
                    return;
                }
                String name = args[1].trim();
                boolean removed = service.removePlayer(name);
                if (removed) {
                    sender.sendMessage(Messages.of(t, TranslationKey.WHITELIST_REMOVED, name));
                } else {
                    sender.sendMessage(Messages.of(t, TranslationKey.WHITELIST_NOT_ON_LIST, name));
                }
            }
            case "list" -> {
                List<String> names = service.getWhitelistedPlayerNames();
                if (names.isEmpty()) {
                    sender.sendMessage(Messages.of(t, TranslationKey.WHITELIST_LIST_EMPTY));
                } else {
                    sender.sendMessage(Messages.of(t, TranslationKey.WHITELIST_LIST_HEADER, names.size(), String.join(", ", names)));
                }
            }
            case "reload" -> {
                service.reload();
                sender.sendMessage(Messages.of(t, TranslationKey.WHITELIST_RELOADED));
            }
            default -> sender.sendMessage(Messages.of(t, TranslationKey.CMD_UNKNOWN_SUB, sub));
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length == 1) {
            return SubcommandHandler.matching(List.of("on", "off", "add", "remove", "list", "reload", "menu"), args, 0);
        }
        if (args.length == 2) {
            if ("add".equalsIgnoreCase(args[0])) {
                return SubcommandHandler.players(args, 1);
            }
            if ("remove".equalsIgnoreCase(args[0])) {
                return SubcommandHandler.matching(service.getWhitelistedPlayerNames(), args, 1);
            }
        }
        return List.of();
    }

    @Override
    public String permission() {
        return "zn.admin.t3";
    }

    private void openMenu(Player player) {
        WhitelistDialog.show(plugin, player, service, DialogOrigin.NONE);
    }
}
