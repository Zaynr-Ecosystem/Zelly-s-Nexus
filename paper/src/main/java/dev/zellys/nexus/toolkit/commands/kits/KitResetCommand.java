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
package dev.zellys.nexus.toolkit.commands.kits;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.entity.Player;

public final class KitResetCommand extends KitSubcommand {

    public KitResetCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "kitreset", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 2) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_KIT, "kitreset <kit> <player>");
            return;
        }
        ToolkitData.Kit kit = data.kits.get(args[0].toLowerCase());
        if (kit == null) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_KIT_NOT_FOUND, args[0]);
            return;
        }
        Player target = domain.findPlayer(args[1]);
        if (target == null) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        kit.lastUsed().remove(target.getUniqueId());
        domain.send(source.getSender(), TranslationKey.TOOLKIT_KIT_RESET, kit.name(), target.getName());
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return args.length <= 1
                ? domain.startingWith(List.copyOf(data.kits.keySet()), args, 0)
                : domain.playerNames(args, 1);
    }
}
