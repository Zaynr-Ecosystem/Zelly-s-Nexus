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
import java.util.Collection;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

public final class TimeCommand extends ToolkitCommand {

    private static final List<String> TIME_PRESETS = List.of("day", "noon", "night", "midnight");
    private static final List<String> TIME_TICKS = List.of("0", "1000", "6000", "13000", "18000");

    public TimeCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "time", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_TIME);
            return;
        }
        long ticks = switch (args[0].toLowerCase()) {
            case "day" -> 1000L;
            case "noon" -> 6000L;
            case "night" -> 13000L;
            case "midnight" -> 18000L;
            default -> {
                try {
                    yield Long.parseLong(args[0]);
                } catch (NumberFormatException e) {
                    yield -1L;
                }
            }
        };
        if (ticks < 0) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_INVALID_TIME, args[0]);
            return;
        }
        World world = null;
        if (Bukkit.getServer() != null) {
            if (args.length >= 2) {
                world = Bukkit.getWorld(args[1]);
            }
            if (world == null && source.getSender() instanceof Player p) {
                world = p.getWorld();
            }
            if (world == null && !Bukkit.getWorlds().isEmpty()) {
                world = Bukkit.getWorlds().get(0);
            }
        }
        if (world == null) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_WORLD, "time <day|noon|night|midnight|ticks> [world]");
            return;
        }
        final World targetWorld = world;
        domain.runGlobal(() -> {
            try {
                targetWorld.setTime(ticks);
            } catch (IllegalArgumentException noWorldClock) {
                domain.send(source.getSender(), TranslationKey.TOOLKIT_TIME_NO_CLOCK, targetWorld.getName());
                return;
            }
            domain.send(source.getSender(), TranslationKey.TOOLKIT_TIME_SET, args[0]);
        });
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            List<String> options = new java.util.ArrayList<>(TIME_PRESETS);
            options.addAll(TIME_TICKS);
            return domain.startingWith(options, args, 0);
        }
        return Bukkit.getServer() == null ? List.of() : domain.startingWith(Bukkit.getWorlds().stream().map(World::getName).toList(), args, 1);
    }
}
