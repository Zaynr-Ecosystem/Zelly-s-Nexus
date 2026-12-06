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
        Player target = domain.findAuthedPlayer(sender, args[0]);
        if (target == null) {
            return;
        }
        if (domain.refusedByIgnore(sender, target.getUniqueId(), target.getName())) {
            return;
        }
        if (data.msgToggle.getOrDefault(target.getUniqueId(), false)) {
            return;
        }
        String text = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        domain.send(target, TranslationKey.TOOLKIT_MSG_RECEIVED, sender.getName(), text);
        domain.send(sender, TranslationKey.TOOLKIT_MSG_SENT, target.getName(), text);
        if (data.afk.contains(target.getUniqueId())) {
            domain.send(sender, TranslationKey.AFK_TARGET, target.getName());
        }
        if (sender instanceof Player p) {
            data.lastMessager.put(target.getUniqueId(), p.getUniqueId());
            data.lastMessager.put(p.getUniqueId(), target.getUniqueId());
        }
        for (Player online : domain.authedOnlinePlayers()) {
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
