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

    private static final List<String> ACTIONS = List.of("read", "send", "sendall", "clear");
    public static final String SENDALL_PERMISSION = "zn.player.mail.sendall";
    private static final java.time.format.DateTimeFormatter STAMP = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        .withZone(java.time.ZoneId.systemDefault());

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
                if (domain.refusedByIgnore(sender, targetId, args[1])) {
                    return;
                }
                data.mail.computeIfAbsent(targetId, k -> new CopyOnWriteArrayList<>()).add(format(sender, args, 2));
                data.saveMail();
                domain.send(sender, TranslationKey.TOOLKIT_MAIL_SENT, args[1]);
            }
            case "sendall" -> {
                if (!sender.hasPermission(SENDALL_PERMISSION)) {
                    domain.send(sender, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                if (args.length < 2) {
                    domain.send(sender, TranslationKey.TOOLKIT_MAIL_USAGE);
                    return;
                }
                String text = format(sender, args, 1);
                java.util.Set<java.util.UUID> targets = new java.util.LinkedHashSet<>();
                for (var off : Bukkit.getOfflinePlayers()) {
                    targets.add(off.getUniqueId());
                }
                for (Player online : Bukkit.getOnlinePlayers()) {
                    targets.add(online.getUniqueId());
                }
                if (sender instanceof Player self) {
                    targets.remove(self.getUniqueId());
                    targets.removeIf(id -> data.isIgnoring(id, self.getUniqueId()));
                }
                for (java.util.UUID id : targets) {
                    data.mail.computeIfAbsent(id, k -> new CopyOnWriteArrayList<>()).add(text);
                }
                data.saveMail();
                domain.send(sender, TranslationKey.TOOLKIT_MAIL_SENT_ALL, targets.size());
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

    public static String format(CommandSender sender, String[] args, int from) {
        return "[" + STAMP.format(java.time.Instant.now()) + "] " + sender.getName() + ": " + String.join(" ", Arrays.copyOfRange(args, from, args.length));
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return domain.startingWith(ACTIONS.stream().filter(a -> !a.equals("sendall") || source.getSender().hasPermission(SENDALL_PERMISSION)).toList(), args, 0);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("send")) return domain.playerNames(args, 1);
        return List.of();
    }
}
