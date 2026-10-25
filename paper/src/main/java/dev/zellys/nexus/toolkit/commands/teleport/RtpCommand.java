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
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

public final class RtpCommand extends ToolkitCommand {

    public RtpCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "rtp", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        World world = player.getWorld();
        ToolkitData.TprRange range = data.tprRange();
        int min = Math.min(range.min(), range.max());
        int max = Math.max(range.min(), range.max());
        int span = Math.max(1, max - min);
        int x = min + ThreadLocalRandom.current().nextInt(span);
        int z = min + ThreadLocalRandom.current().nextInt(span);
        int y = world.getHighestBlockYAt(x, z);
        Location target = new Location(world, x + 0.5, y + 1.0, z + 0.5, player.getLocation().getYaw(), player.getLocation().getPitch());
        player.teleportAsync(target).thenAccept(ok -> {
            if (Boolean.TRUE.equals(ok)) {
                domain.send(player, TranslationKey.TOOLKIT_TP_RANDOM, x, y, z);
            }
        });
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
