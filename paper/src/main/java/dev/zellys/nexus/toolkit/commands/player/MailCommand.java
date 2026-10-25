/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.toolkit.commands.player;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class MailCommand extends ToolkitCommand {

    private static final List<String> ACTIONS = List.of("read", "send", "clear");

    public MailCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "mail", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        String action = args.length > 0 ? args[0].toLowerCase() : "";
        switch (action) {
            case "read" -> {
                if (sender instanceof Player player) {
                    List<String> inbox = data.mail.getOrDefault(player.getUniqueId(), List.of());
                    if (inbox.isEmpty()) {
                        domain.send(player, TranslationKey.TOOLKIT_MAIL_NONE);
                    } else {
                        for (String line : inbox) {
                            domain.send(player, TranslationKey.TOOLKIT_MAIL_READ, line);
                        }
                    }
                } else {
                    domain.send(sender, TranslationKey.CMD_PLAYER_ONLY);
                }
            }
            case "send" -> {
                if (args.length < 3) {
                    domain.send(sender, TranslationKey.TOOLKIT_MAIL_USAGE);
                    return;
                }
                Player target = domain.findPlayer(args[1]);
                java.util.UUID targetId = target != null ? target.getUniqueId() : null;
                if (targetId == null && Bukkit.getServer() != null) {
                    var off = Bukkit.getOfflinePlayer(args[1]);
                    if (off.hasPlayedBefore() || off.isOnline()) {
                        targetId = off.getUniqueId();
                    }
                }
                if (targetId == null) {
                    domain.send(sender, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
                    return;
                }
                String text = sender.getName() + ": " + String.join(" ", Arrays.copyOfRange(args, 2, args.length));
                data.mail.computeIfAbsent(targetId, k -> new CopyOnWriteArrayList<>()).add(text);
                data.saveMail();
                domain.send(sender, TranslationKey.TOOLKIT_MAIL_SENT, args[1]);
            }
            case "clear" -> {
                if (sender instanceof Player player) {
                    data.mail.remove(player.getUniqueId());
                    data.saveMail();
                    domain.send(player, TranslationKey.TOOLKIT_MAIL_CLEARED);
                } else {
                    domain.send(sender, TranslationKey.CMD_PLAYER_ONLY);
                }
            }
            default -> domain.send(sender, TranslationKey.TOOLKIT_MAIL_USAGE);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) return domain.startingWith(ACTIONS, args, 0);
        if (args.length == 2 && args[0].equalsIgnoreCase("send")) return domain.playerNames(args, 1);
        return List.of();
    }
}
