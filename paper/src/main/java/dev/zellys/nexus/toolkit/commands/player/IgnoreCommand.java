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
import java.util.Collection;
import org.bukkit.entity.Player;

public final class IgnoreCommand extends ToolkitCommand {

    public IgnoreCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "ignore", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_TARGET, "ignore <player>");
            return;
        }
        Player target = domain.findPlayer(args[0]);
        if (target == null) {
            domain.send(player, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        boolean added = data.toggleIgnore(player.getUniqueId(), target.getUniqueId());
        domain.send(player, added ? TranslationKey.TOOLKIT_IGNORE_ADDED : TranslationKey.TOOLKIT_IGNORE_REMOVED, target.getName());
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.playerNames(args, 0);
    }
}
