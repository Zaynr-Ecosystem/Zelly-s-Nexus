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
package dev.zellys.nexus.toolkit.commands.server;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Arrays;
import java.util.Collection;
import org.bukkit.TreeType;
import org.bukkit.entity.Player;

public final class TreeCommand extends ToolkitCommand {

    public TreeCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "tree", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        TreeType type = TreeType.TREE;
        if (args.length >= 1) {
            try {
                type = TreeType.valueOf(args[0].toUpperCase());
            } catch (IllegalArgumentException ignored) {
            }
        }
        final TreeType finalType = type;
        domain.runOnOwner(player, () -> {
            var target = player.getTargetBlockExact(6);
            var loc = target != null ? target.getLocation().add(0, 1, 0) : player.getLocation();
            boolean success = loc.getWorld().generateTree(loc, finalType);
            if (success) {
                domain.send(player, TranslationKey.TOOLKIT_TREE_PLACED);
            } else {
                domain.send(player, TranslationKey.TOOLKIT_REPAIR_NOTHING);
            }
        });
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.startingWith(Arrays.stream(TreeType.values()).map(Enum::name).toList(), args, 0);
    }
}
