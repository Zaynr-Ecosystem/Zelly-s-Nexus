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
import org.bukkit.Statistic;
import org.bukkit.entity.Player;

public final class PlaytimeCommand extends ToolkitCommand {

    public PlaytimeCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "playtime", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player target = domain.targetOrSelf(source, args, 0);
        if (target == null) return;
        var sender = source.getSender();
        domain.runOnOwner(target, () -> {
            int ticks = target.getStatistic(Statistic.PLAY_ONE_MINUTE);
            long hours = ticks / (20 * 3600);
            long minutes = (ticks % (20 * 3600)) / (20 * 60);
            domain.send(sender, TranslationKey.TOOLKIT_PLAYTIME, target.getName(), hours + "h " + minutes + "m");
        });
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.playerNames(args, 0);
    }
}
