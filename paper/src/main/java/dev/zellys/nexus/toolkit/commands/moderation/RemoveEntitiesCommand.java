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
package dev.zellys.nexus.toolkit.commands.moderation;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;

public final class RemoveEntitiesCommand extends ToolkitCommand {

    public RemoveEntitiesCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "removeentities", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        World world = source.getSender() instanceof Player p ? p.getWorld() : (Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0));
        if (world == null) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_WORLD, "removeentities [world]");
            return;
        }
        int count = 0;
        for (Entity e : world.getEntities()) {
            if (e instanceof Monster) {
                e.remove();
                count++;
            }
        }
        domain.send(source.getSender(), TranslationKey.TOOLKIT_REMOVE_ENTITIES, count);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
