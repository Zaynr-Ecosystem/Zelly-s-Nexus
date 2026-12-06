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

public final class MsgtoggleCommand extends ToolkitCommand {

    public MsgtoggleCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "msgtoggle", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        boolean enable = data.msgToggle.merge(player.getUniqueId(), true, (old, unused) -> !old);
        domain.send(player, enable ? TranslationKey.TOOLKIT_MSG_TOGGLE_ON : TranslationKey.TOOLKIT_MSG_TOGGLE_OFF);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return domain.startingWith(List.of("on", "off"), args, 0);
        }
        return List.of();
    }
}
