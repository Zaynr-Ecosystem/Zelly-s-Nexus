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
package dev.zellys.nexus.toolkit.commands.moderation;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Arrays;
import java.util.Collection;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class SudoCommand extends ToolkitCommand {

    public SudoCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "sudo", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 2) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_SUDO);
            return;
        }
        Player target = domain.findPlayer(args[0]);
        if (target == null) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        String cmd = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        domain.runOnOwner(target, () -> {
            if (cmd.startsWith("c:")) {
                target.chat(cmd.substring(2));
            } else {
                Bukkit.dispatchCommand(target, cmd.startsWith("/") ? cmd.substring(1) : cmd);
            }
        });
        domain.send(source.getSender(), TranslationKey.TOOLKIT_SUDO, target.getName(), cmd);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.playerNames(args, 0);
    }
}
