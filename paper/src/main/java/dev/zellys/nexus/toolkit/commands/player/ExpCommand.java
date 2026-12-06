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
import org.bukkit.entity.Player;

public final class ExpCommand extends ToolkitCommand {

    public ExpCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "exp", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player target = domain.targetOrSelf(source, args, 0);
        if (target == null) {
            return;
        }
        Integer giveAmount = null;
        if (args.length >= 2) {
            try {
                giveAmount = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_TARGET, "exp <player> <amount>");
                return;
            }
        }
        final Integer amountToGive = giveAmount;
        var sender = source.getSender();
        domain.runOnOwner(target, () -> {
            if (amountToGive != null) {
                target.giveExp(amountToGive);
            }
            domain.send(sender, TranslationKey.TOOLKIT_INFO, target.getName() + " level: " + target.getLevel() + " (exp: " + target.getTotalExperience() + ")");
        });
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.playerNames(args, 0);
    }
}
