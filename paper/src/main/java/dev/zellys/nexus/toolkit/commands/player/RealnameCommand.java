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
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;

public final class RealnameCommand extends ToolkitCommand {

    public RealnameCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "realname", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_REALNAME);
            return;
        }
        String query = args[0].toLowerCase();
        for (Map.Entry<UUID, String> entry : data.nicknames.entrySet()) {
            if (entry.getValue().toLowerCase().contains(query)) {
                String real = Bukkit.getServer() != null ? Bukkit.getOfflinePlayer(entry.getKey()).getName() : entry.getKey().toString();
                domain.send(source.getSender(), TranslationKey.TOOLKIT_REALNAME, entry.getValue(), real != null ? real : "unknown");
                return;
            }
        }
        domain.send(source.getSender(), TranslationKey.TOOLKIT_PLAYER_OFFLINE);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.playerNames(args, 0);
    }
}
