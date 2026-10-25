/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.jail;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class JailSubcommand implements SubcommandHandler {
    private final ZellysNexus plugin;
    private final JailService service;

    public JailSubcommand(ZellysNexus plugin, JailService service) {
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
                List<String> cells = service.getJailNames();
                sender.sendMessage(Messages.of(t, TranslationKey.JAIL_LIST_HEADER, cells.size(), String.join(", ", cells)));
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
            case "set" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_PLAYER_ONLY));
                    return;
                }
                if (args.length < 2) {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_USAGE, "/zn jail set <name>"));
                    return;
                }
                String name = args[1].trim();
                service.addJail(name, player.getLocation());
                sender.sendMessage(Messages.of(t, TranslationKey.JAIL_SET, name));
            }
            case "del" -> {
                if (args.length < 2) {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_USAGE, "/zn jail del <name>"));
                    return;
                }
                String name = args[1].trim();
                boolean deleted = service.deleteJail(name);
                if (deleted) {
                    sender.sendMessage(Messages.of(t, TranslationKey.JAIL_DELETED, name));
                } else {
                    sender.sendMessage(Messages.of(t, TranslationKey.JAIL_NOT_FOUND, name));
                }
            }
            case "list" -> {
                List<String> cells = service.getJailNames();
                if (cells.isEmpty()) {
                    sender.sendMessage(Messages.of(t, TranslationKey.JAIL_LIST_EMPTY));
                } else {
                    sender.sendMessage(Messages.of(t, TranslationKey.JAIL_LIST_HEADER, cells.size(), String.join(", ", cells)));
                }
            }
            case "player" -> {
                if (args.length < 3) {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_USAGE, "/zn jail player <player> <jail> [duration] [reason]"));
                    return;
                }
                String targetName = args[1];
                Player target = Bukkit.getPlayer(targetName);
                if (target == null) {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_UNKNOWN_SUB, targetName));
                    return;
                }
                String jailName = args[2];
                if (service.getJail(jailName) == null) {
                    sender.sendMessage(Messages.of(t, TranslationKey.JAIL_NOT_FOUND, jailName));
                    return;
                }
                String durStr = args.length > 3 ? args[3] : service.defaultDuration();
                long dur = JailService.parseDurationMillis(durStr);
                String reason = args.length > 4 ? joinArgs(args, 4) : "Staff disciplinary action";

                boolean jailed = service.jailPlayer(target, jailName, dur, reason);
                if (jailed) {
                    sender.sendMessage(Messages.of(t, TranslationKey.JAIL_PLAYER_JAILED, target.getName(), jailName, durStr, reason));
                }
            }
            case "unjail" -> {
                if (args.length < 2) {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_USAGE, "/zn jail unjail <player>"));
                    return;
                }
                String targetName = args[1].trim();
                boolean unjailed = service.unjailPlayer(targetName);
                if (unjailed) {
                    sender.sendMessage(Messages.of(t, TranslationKey.JAIL_PLAYER_UNJAILED, targetName));
                } else {
                    sender.sendMessage(Messages.of(t, TranslationKey.JAIL_NOT_JAILED, targetName));
                }
            }
            case "jailed" -> {
                List<JailData.JailedRecord> list = service.getAllJailed();
                if (list.isEmpty()) {
                    sender.sendMessage(Messages.of(t, TranslationKey.JAIL_JAILED_LIST_EMPTY));
                } else {
                    sender.sendMessage(Messages.of(t, TranslationKey.JAIL_JAILED_LIST_HEADER, list.size()));
                    for (JailData.JailedRecord rec : list) {
                        sender.sendMessage(Messages.of(t, TranslationKey.JAIL_JAILED_ENTRY, rec.name(), rec.jailName(), JailService.formatDuration(rec.remainingSeconds())));
                    }
                }
            }
            default -> sender.sendMessage(Messages.of(t, TranslationKey.CMD_UNKNOWN_SUB, sub));
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length == 1) {
            return SubcommandHandler.matching(List.of("set", "del", "list", "player", "unjail", "jailed", "menu"), args, 0);
        }
        if (args.length == 2) {
            if ("del".equalsIgnoreCase(args[0])) {
                return SubcommandHandler.matching(service.getJailNames(), args, 1);
            }
            if ("player".equalsIgnoreCase(args[0])) {
                return SubcommandHandler.players(args, 1);
            }
            if ("unjail".equalsIgnoreCase(args[0])) {
                return SubcommandHandler.matching(service.getAllJailed().stream().map(JailData.JailedRecord::name).toList(), args, 1);
            }
        }
        if (args.length == 3 && "player".equalsIgnoreCase(args[0])) {
            return SubcommandHandler.matching(service.getJailNames(), args, 2);
        }
        if (args.length == 4 && "player".equalsIgnoreCase(args[0])) {
            return SubcommandHandler.matching(List.of("5m", "15m", "30m", "1h", "1d"), args, 3);
        }
        return List.of();
    }

    @Override
    public String permission() {
        return "zn.admin.t1";
    }

    private void openMenu(Player player) {
        JailDialog.show(plugin, player, service, DialogOrigin.NONE);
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
