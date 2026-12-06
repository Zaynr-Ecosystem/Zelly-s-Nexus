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
package dev.zellys.nexus.toolkit.commands.player;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.WeatherType;
import org.bukkit.entity.Player;

public final class PweatherCommand extends ToolkitCommand {

    private static final List<String> TYPES = List.of("clear", "downfall", "reset");

    public PweatherCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "pweather", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_WORLD, "pweather <clear|rain|reset>");
            return;
        }
        String val = args[0].toLowerCase();
        if (val.equals("reset")) {
            player.resetPlayerWeather();
            data.pweather.remove(player.getUniqueId());
            domain.send(player, TranslationKey.TOOLKIT_PWEATHER_SET, "normal");
        } else {
            WeatherType wt = val.equals("downfall") || val.equals("rain") ? WeatherType.DOWNFALL : WeatherType.CLEAR;
            player.setPlayerWeather(wt);
            data.pweather.put(player.getUniqueId(), wt);
            domain.send(player, TranslationKey.TOOLKIT_PWEATHER_SET, val);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.startingWith(TYPES, args, 0);
    }
}
