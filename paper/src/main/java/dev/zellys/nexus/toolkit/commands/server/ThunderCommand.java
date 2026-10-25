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
import java.util.Collection;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

public final class ThunderCommand extends ToolkitCommand {

    public ThunderCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "thunder", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        World world = null;
        if (args.length >= 1) {
            world = Bukkit.getWorld(args[0]);
        }
        if (world == null && source.getSender() instanceof Player p) {
            world = p.getWorld();
        }
        if (world == null) {
            world = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
        }
        if (world == null) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_WORLD);
            return;
        }
        boolean newState = !world.isThundering();
        world.setThundering(newState);
        domain.send(source.getSender(), TranslationKey.TOOLKIT_THUNDER, newState ? "enabled" : "disabled");
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.startingWith(Bukkit.getWorlds().stream().map(World::getName).toList(), args, 0);
    }
}
