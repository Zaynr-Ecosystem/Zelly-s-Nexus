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
package dev.zellys.nexus.toolkit.commands.items;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

public final class BreakCommand extends ToolkitCommand {

    public BreakCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "break", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        domain.runOnOwner(player, () -> {
            Block target = player.getTargetBlockExact(6);
            if (target == null || target.isEmpty()) {
                domain.send(player, TranslationKey.TOOLKIT_REPAIR_NOTHING);
                return;
            }
            target.breakNaturally();
            domain.send(player, TranslationKey.TOOLKIT_BREAK_DONE);
        });
    }
}
