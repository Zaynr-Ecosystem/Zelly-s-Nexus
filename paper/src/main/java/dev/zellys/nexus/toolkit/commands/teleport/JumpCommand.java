/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.toolkit.commands.teleport;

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
        player.teleportAsync(target.getLocation().add(0.5, 1.0, 0.5)).thenAccept(ok -> {
            if (Boolean.TRUE.equals(ok)) {
                domain.send(player, TranslationKey.TOOLKIT_JUMP);
            }
        });
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
