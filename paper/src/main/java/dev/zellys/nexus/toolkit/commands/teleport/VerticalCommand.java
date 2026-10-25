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
import dev.zellys.nexus.toolkit.commands.TeleportCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

public final class VerticalCommand {

    private final TeleportCommands domain;

    public VerticalCommand(TeleportCommands domain) {
        this.domain = domain;
    }

    public void register() {
        domain.register("top", this::executeTop, (s, a) -> List.of(), false);
        domain.register("bottom", this::executeBottom, (s, a) -> List.of(), false);
        domain.register("jump", this::executeJump, (s, a) -> List.of(), false);
    }

    public void executeTop(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        World world = player.getWorld();
        if (world != null) {
            domain.teleport(player, world.getHighestBlockAt(player.getLocation()).getLocation().add(0, 1, 0), TranslationKey.TOOLKIT_TOP);
        }
    }

    public void executeBottom(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        World world = player.getWorld();
        if (world != null) {
            Location l = player.getLocation();
            domain.teleport(player, new Location(world, l.getX(), world.getMinHeight() + 1, l.getZ()), TranslationKey.TOOLKIT_BOTTOM);
        }
    }

    public void executeJump(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        Block target = player.getTargetBlockExact(32);
        if (target != null && target.getWorld() != null) {
            domain.teleport(player, target.getLocation().add(0, 1, 0), TranslationKey.TOOLKIT_JUMP);
        }
    }
}
