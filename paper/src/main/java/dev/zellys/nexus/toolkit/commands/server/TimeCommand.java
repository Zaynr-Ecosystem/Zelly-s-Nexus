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
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_WORLD);
            return;
        }
        final World targetWorld = world;
        domain.runGlobal(() -> targetWorld.setTime(ticks));
        domain.send(source.getSender(), TranslationKey.TOOLKIT_TIME_SET, args[0]);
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
