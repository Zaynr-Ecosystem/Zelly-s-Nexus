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
import dev.zellys.nexus.toolkit.commands.PlayerCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class MessageCommand {

    private final PlayerCommands domain;
    private final ToolkitData data;

    public MessageCommand(PlayerCommands domain, ToolkitData data) {
        this.domain = domain;
        this.data = data;
    }

    public void register() {
        domain.register("msg", this::executeMsg, (s, a) -> domain.playerNames(a, 0), true);
        domain.register("reply", this::executeReply, (s, a) -> List.of(), false);
        domain.alias("r", "reply");
        domain.register("msgtoggle", this::executeMsgtoggle, (s, a) -> List.of(), false);
        domain.register("socialspy", this::executeSocialspy, (s, a) -> List.of(), false);
    }

    public void executeMsg(CommandSourceStack source, String[] args) {
        if (args.length < 2) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_MSG);
            return;
        }
        Player target = domain.findPlayer(args[0]);
        if (target == null) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        deliver(source.getSender(), target, String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
    }

    public void executeReply(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_REPLY);
            return;
        }
        UUID last = data.lastMessager.get(player.getUniqueId());
        Player target = last != null && Bukkit.getServer() != null ? Bukkit.getPlayer(last) : null;
        if (target == null) {
            domain.send(player, TranslationKey.TOOLKIT_NO_REPLY);
            return;
        }
        deliver(player, target, String.join(" ", args));
    }

    private void deliver(CommandSender from, Player target, String text) {
        if (data.msgToggle.getOrDefault(target.getUniqueId(), false)) {
            return;
        }
        domain.send(target, TranslationKey.TOOLKIT_MSG_RECEIVED, from.getName(), text);
        domain.send(from, TranslationKey.TOOLKIT_MSG_SENT, target.getName(), text);
        if (from instanceof Player sender) {
            data.lastMessager.put(target.getUniqueId(), sender.getUniqueId());
            data.lastMessager.put(sender.getUniqueId(), target.getUniqueId());
        }
        for (Player online : domain.onlinePlayers()) {
            if (!online.equals(from) && !online.equals(target) && data.socialSpy.getOrDefault(online.getUniqueId(), false)) {
                domain.send(online, TranslationKey.TOOLKIT_MSG_RECEIVED, from.getName() + " -> " + target.getName(), text);
            }
        }
    }

    public void executeMsgtoggle(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        boolean enable = data.msgToggle.merge(player.getUniqueId(), true, (old, unused) -> !old);
        domain.send(player, enable ? TranslationKey.TOOLKIT_MSG_TOGGLE_ON : TranslationKey.TOOLKIT_MSG_TOGGLE_OFF);
    }

    public void executeSocialspy(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        boolean enable = data.socialSpy.merge(player.getUniqueId(), true, (old, unused) -> !old);
        domain.send(player, enable ? TranslationKey.TOOLKIT_SOCIALSPY_ON : TranslationKey.TOOLKIT_SOCIALSPY_OFF);
    }
}
