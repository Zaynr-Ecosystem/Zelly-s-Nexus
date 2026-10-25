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
package dev.zellys.nexus.toolkit.commands.player;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public final class NearCommand extends ToolkitCommand {

    public NearCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "near", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        Location origin = player.getLocation();
        double radius = 100.0;
        List<String> nearby = new ArrayList<>();
        for (Player other : domain.onlinePlayers()) {
            if (!other.equals(player) && other.getWorld().equals(player.getWorld())) {
                if (other.getLocation().distanceSquared(origin) <= radius * radius) {
                    nearby.add(other.getName());
                }
            }
        }
        if (nearby.isEmpty()) {
            domain.send(player, TranslationKey.TOOLKIT_NEAR_NONE);
        } else {
            domain.send(player, TranslationKey.TOOLKIT_NEAR, String.join(", ", nearby));
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
