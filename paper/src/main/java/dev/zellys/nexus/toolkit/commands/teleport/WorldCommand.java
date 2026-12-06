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
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

public final class WorldCommand extends ToolkitCommand {

    public WorldCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "world", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_WORLD, "world <world>");
            return;
        }
        World targetWorld = Bukkit.getWorld(args[0]);
        if (targetWorld == null) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_WORLD, "world <world>");
            return;
        }
        AsyncFailures.logged(player.teleportAsync(targetWorld.getSpawnLocation()).thenAccept(ok -> {
            if (Boolean.TRUE.equals(ok)) {
                domain.send(player, TranslationKey.TOOLKIT_SPAWN_TELEPORT);
            }
        }));
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (Bukkit.getServer() == null) {
            return java.util.List.of();
        }
        return domain.startingWith(Bukkit.getWorlds().stream().map(World::getName).toList(), args, 0);
    }
}
