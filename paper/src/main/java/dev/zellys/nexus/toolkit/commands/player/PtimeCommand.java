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

public final class PtimeCommand extends ToolkitCommand {

    private static final List<String> PRESETS = List.of("day", "night", "reset");

    public PtimeCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "ptime", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_WORLD, "ptime <day|noon|night|midnight|ticks|reset>");
            return;
        }
        String val = args[0].toLowerCase();
        if (val.equals("reset")) {
            player.resetPlayerTime();
            data.ptime.remove(player.getUniqueId());
            domain.send(player, TranslationKey.TOOLKIT_PTIME_SET, "normal");
        } else {
            long ticks = val.equals("night") ? 13000L : 1000L;
            player.setPlayerTime(ticks, false);
            data.ptime.put(player.getUniqueId(), ticks);
            domain.send(player, TranslationKey.TOOLKIT_PTIME_SET, val);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.startingWith(PRESETS, args, 0);
    }
}
