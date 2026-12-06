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
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

public final class GamemodeCommand extends ToolkitCommand {

    private static final List<String> MODES = List.of("survival", "creative", "adventure", "spectator");

    public GamemodeCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "gamemode", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_GAMEMODE);
            return;
        }
        GameMode mode;
        try {
            mode = GameMode.valueOf(args[0].toUpperCase());
        } catch (IllegalArgumentException e) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_GAMEMODE);
            return;
        }
        Player target = domain.targetOrSelf(source, args, 1);
        if (target == null) {
            return;
        }
        domain.runOnOwner(target, () -> target.setGameMode(mode));
        domain.send(source.getSender(), TranslationKey.TOOLKIT_GAMEMODE_SET, mode.name());
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return args.length <= 1 ? domain.startingWith(MODES, args, 0) : domain.playerNames(args, 1);
    }
}
