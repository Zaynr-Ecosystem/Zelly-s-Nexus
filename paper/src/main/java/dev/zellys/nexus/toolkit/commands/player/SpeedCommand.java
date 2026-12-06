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
import org.bukkit.entity.Player;

public final class SpeedCommand extends ToolkitCommand {

    private static final List<String> SPEEDS = List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10");

    public SpeedCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "speed", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        float value;
        try {
            value = args.length > 0 ? Float.parseFloat(args[0]) : -1.0f;
        } catch (NumberFormatException e) {
            value = -1.0f;
        }
        if (value < 1.0f || value > 10.0f) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_SPEED);
            return;
        }
        Player target = domain.targetOrSelf(source, args, 1);
        if (target == null) {
            return;
        }
        float scaled = value / 10.0f;
        domain.runOnOwner(target, () -> {
            target.setWalkSpeed(scaled);
            target.setFlySpeed(scaled);
        });
        domain.send(source.getSender(), TranslationKey.TOOLKIT_SPEED_SET, args[0]);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return args.length <= 1 ? domain.startingWith(SPEEDS, args, 0) : domain.playerNames(args, 1);
    }
}
