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

public final class WeatherCommand extends ToolkitCommand {

    private static final List<String> WEATHER_TYPES = List.of("clear", "rain", "thunder");

    public WeatherCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "weather", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_WEATHER);
            return;
        }
        String type = args[0].toLowerCase();
        boolean thunder = type.equals("thunder");
        boolean storm = thunder || type.equals("rain") || type.equals("storm");
        if (!storm && !type.equals("clear")) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_WEATHER);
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
        domain.runGlobal(() -> {
            targetWorld.setStorm(storm);
            targetWorld.setThundering(thunder);
        });
        domain.send(source.getSender(), TranslationKey.TOOLKIT_WEATHER_SET, args[0]);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return args.length <= 1
                ? domain.startingWith(WEATHER_TYPES, args, 0)
                : domain.startingWith(Bukkit.getWorlds().stream().map(World::getName).toList(), args, 1);
    }
}
