/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.thor;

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

public final class ThorSubcommand implements SubcommandHandler {
    private final ZellysNexus plugin;
    private final ThorService service;

    public ThorSubcommand(ZellysNexus plugin, ThorService service) {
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
                sender.sendMessage(Messages.of(t, TranslationKey.CMD_USAGE, "/zn thor [cursor|player <name>|options] [count]"));
            }
            return;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "options", "menu" -> {
                if (sender instanceof Player player) {
                    openMenu(player);
                } else {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_PLAYER_ONLY));
                }
            }
            case "cursor" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_PLAYER_ONLY));
                    return;
                }
                int count = parseCount(args, 1, service.strikeCount());
                boolean struck = service.strikeCursor(player, count);
                if (struck) {
                    player.sendMessage(Messages.of(t, TranslationKey.THOR_STRUCK_CURSOR, count));
                } else {
                    player.sendMessage(Messages.of(t, TranslationKey.THOR_NO_TARGET));
                }
            }
            case "player" -> {
                if (args.length < 2) {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_USAGE, "/zn thor player <name> [count]"));
                    return;
                }
                String targetName = args[1];
                Player target = Bukkit.getPlayer(targetName);
                if (target == null) {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_UNKNOWN_SUB, targetName));
                    return;
                }
                int count = parseCount(args, 2, service.strikeCount());
                service.strikePlayer(target, count);
                sender.sendMessage(Messages.of(t, TranslationKey.THOR_STRUCK_PLAYER, target.getName(), count));
            }
            default -> {
                // If the first argument is a player name, support "/thor <player> [count]"
                Player target = Bukkit.getPlayer(args[0]);
                if (target != null) {
                    int count = parseCount(args, 1, service.strikeCount());
                    service.strikePlayer(target, count);
                    sender.sendMessage(Messages.of(t, TranslationKey.THOR_STRUCK_PLAYER, target.getName(), count));
                } else if (sender instanceof Player player && "smite".equalsIgnoreCase(sub)) {
                    boolean struck = service.strikeCursor(player, service.strikeCount());
                    if (struck) {
                        player.sendMessage(Messages.of(t, TranslationKey.THOR_STRUCK_CURSOR, service.strikeCount()));
                    } else {
                        player.sendMessage(Messages.of(t, TranslationKey.THOR_NO_TARGET));
                    }
                } else {
                    sender.sendMessage(Messages.of(t, TranslationKey.CMD_UNKNOWN_SUB, sub));
                }
            }
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length == 1) {
            return SubcommandHandler.matching(List.of("cursor", "player", "options", "menu"), args, 0);
        }
        if (args.length == 2 && "player".equalsIgnoreCase(args[0])) {
            return SubcommandHandler.players(args, 1);
        }
        if (args.length == 2 && "cursor".equalsIgnoreCase(args[0])) {
            return SubcommandHandler.matching(List.of("1", "2", "3", "5", "10"), args, 1);
        }
        if (args.length == 3 && "player".equalsIgnoreCase(args[0])) {
            return SubcommandHandler.matching(List.of("1", "2", "3", "5", "10"), args, 2);
        }
        return List.of();
    }

    @Override
    public String permission() {
        return "zn.admin.t2";
    }

    private void openMenu(Player player) {
        ThorDialog.show(plugin, player, service, DialogOrigin.NONE);
    }

    private int parseCount(String[] args, int index, int fallback) {
        if (args.length > index) {
            try {
                return Math.max(1, Math.min(10, Integer.parseInt(args[index])));
            } catch (NumberFormatException ignored) {
            }
        }
        return fallback;
    }
}
