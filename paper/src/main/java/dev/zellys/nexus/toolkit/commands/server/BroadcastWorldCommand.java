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
package dev.zellys.nexus.toolkit.commands.server;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

public final class BroadcastWorldCommand extends ToolkitCommand {

    public BroadcastWorldCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "broadcastworld", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 2) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_WORLD, "broadcastworld <world> <message>");
            return;
        }
        World world = Bukkit.getWorld(args[0]);
        if (world == null) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_WORLD, "broadcastworld <world> <message>");
            return;
        }
        String message = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        var comp = net.kyori.adventure.text.Component.text(message);
        for (Player p : world.getPlayers()) {
            if (dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(p)) {
                p.sendMessage(comp);
            }
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return args.length <= 1
                ? domain.startingWith(Bukkit.getWorlds().stream().map(World::getName).toList(), args, 0)
                : List.of();
    }
}
