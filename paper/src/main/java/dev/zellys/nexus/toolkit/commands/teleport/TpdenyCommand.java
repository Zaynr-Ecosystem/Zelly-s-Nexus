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
import dev.zellys.nexus.toolkit.commands.TeleportCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class TpdenyCommand extends ToolkitCommand {

    public TpdenyCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "tpdeny", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        ToolkitData.TpaRequest req = data.tpaRequests.remove(player.getUniqueId());
        if (req == null) {
            domain.send(player, TranslationKey.TOOLKIT_NO_REQUEST);
            return;
        }
        if (domain instanceof TeleportCommands tc && tc.expired(req)) {
            domain.send(player, TranslationKey.TOOLKIT_REQUEST_EXPIRED);
            return;
        }
        Player sender = Bukkit.getServer() != null ? Bukkit.getPlayer(req.sender()) : null;
        domain.send(player, TranslationKey.TOOLKIT_REQUEST_DENIED);
        if (sender != null) {
            domain.send(sender, TranslationKey.TOOLKIT_REQUEST_DENIED);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
