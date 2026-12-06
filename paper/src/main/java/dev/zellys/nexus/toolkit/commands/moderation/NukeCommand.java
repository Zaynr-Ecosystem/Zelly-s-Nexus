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
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;

public final class NukeCommand extends ToolkitCommand {

    public NukeCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "nuke", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player target = domain.targetOrSelf(source, args, 0);
        if (target == null) {
            return;
        }
        domain.runOnOwner(target, () -> {
            var loc = target.getLocation().add(0, 10, 0);
            for (int i = 0; i < 5; i++) {
                loc.getWorld().spawn(loc, TNTPrimed.class, tnt -> {
                    tnt.setYield(0.0f);
                    tnt.setIsIncendiary(false);
                });
            }
            domain.send(source.getSender(), TranslationKey.TOOLKIT_NUKE, target.getName());
        });
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.playerNames(args, 0);
    }
}
