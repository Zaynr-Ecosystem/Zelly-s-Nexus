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
package dev.zellys.nexus.toolkit.commands.teleport;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.bukkit.entity.Player;

public final class TpacancelCommand extends ToolkitCommand {

    public TpacancelCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "tpacancel", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        UUID targetId = null;
        for (var entry : data.tpaRequests.entrySet()) {
            if (entry.getValue().sender().equals(player.getUniqueId())) {
                targetId = entry.getKey();
                break;
            }
        }
        if (targetId == null) {
            domain.send(player, TranslationKey.TOOLKIT_NO_REQUEST);
            return;
        }
        data.tpaRequests.remove(targetId);
        domain.send(player, TranslationKey.TOOLKIT_REQUEST_CANCELLED);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
