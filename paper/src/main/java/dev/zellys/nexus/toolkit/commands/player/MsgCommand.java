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
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class MsgCommand extends ToolkitCommand {

    public MsgCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "msg", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length < 2) {
            domain.send(sender, TranslationKey.TOOLKIT_USAGE_MSG);
            return;
        }
        Player target = domain.findPlayer(args[0]);
        if (target == null) {
            domain.send(sender, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        if (data.msgToggle.getOrDefault(target.getUniqueId(), false)) {
            return;
        }
        String text = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        domain.send(target, TranslationKey.TOOLKIT_MSG_RECEIVED, sender.getName(), text);
        domain.send(sender, TranslationKey.TOOLKIT_MSG_SENT, target.getName(), text);
        if (sender instanceof Player p) {
            data.lastMessager.put(target.getUniqueId(), p.getUniqueId());
            data.lastMessager.put(p.getUniqueId(), target.getUniqueId());
        }
        for (Player online : domain.onlinePlayers()) {
            if (!online.equals(sender) && !online.equals(target) && data.socialSpy.getOrDefault(online.getUniqueId(), false)) {
                domain.send(online, TranslationKey.TOOLKIT_MSG_RECEIVED, sender.getName() + " -> " + target.getName(), text);
            }
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.playerNames(args, 0);
    }
}
