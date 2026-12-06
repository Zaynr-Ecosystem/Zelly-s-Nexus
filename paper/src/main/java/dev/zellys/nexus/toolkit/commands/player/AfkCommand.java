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
import java.util.List;
import org.bukkit.entity.Player;

public final class AfkCommand extends ToolkitCommand {

    public AfkCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "afk", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        dev.zellys.nexus.toolkit.AfkService afk = dev.zellys.nexus.toolkit.ToolkitModule.afk();
        boolean next = !data.afk.contains(player.getUniqueId());
        if (afk != null) {
            afk.setAfk(player, next);
        } else if (next) {
            data.afk.add(player.getUniqueId());
            domain.send(player, TranslationKey.TOOLKIT_AFK_ON, player.getName());
        } else {
            data.afk.remove(player.getUniqueId());
            domain.send(player, TranslationKey.TOOLKIT_AFK_OFF, player.getName());
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
