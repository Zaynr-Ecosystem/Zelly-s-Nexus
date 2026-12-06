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

import dev.zellys.nexus.thread.AsyncFailures;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

public final class JumpCommand extends ToolkitCommand {

    public JumpCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "jump", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        Block target = player.getTargetBlockExact(100);
        if (target == null) {
            domain.send(player, TranslationKey.TOOLKIT_REPAIR_NOTHING);
            return;
        }
        AsyncFailures.logged(player.teleportAsync(target.getLocation().add(0.5, 1.0, 0.5)).thenAccept(ok -> {
            if (Boolean.TRUE.equals(ok)) {
                domain.send(player, TranslationKey.TOOLKIT_JUMP);
            }
        }));
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
