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

public final class CompassCommand extends ToolkitCommand {

    public CompassCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "compass", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        float yaw = (player.getLocation().getYaw() % 360 + 360) % 360;
        TranslationKey dirKey = TranslationKey.TOOLKIT_COMPASS_NORTH;
        if (yaw >= 45 && yaw < 135) dirKey = TranslationKey.TOOLKIT_COMPASS_EAST;
        else if (yaw >= 135 && yaw < 225) dirKey = TranslationKey.TOOLKIT_COMPASS_SOUTH;
        else if (yaw >= 225 && yaw < 315) dirKey = TranslationKey.TOOLKIT_COMPASS_WEST;
        String dir = domain.translator().get(dirKey);
        domain.send(player, TranslationKey.TOOLKIT_COMPASS, dir, (int) yaw);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
