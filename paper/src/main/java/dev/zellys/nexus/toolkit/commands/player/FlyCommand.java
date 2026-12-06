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

public final class FlyCommand extends ToolkitCommand {

    public FlyCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "fly", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player target = domain.targetOrSelf(source, args, 0);
        if (target == null) {
            return;
        }
        boolean enable = data.flyMode.merge(target.getUniqueId(), true, (old, unused) -> !old);
        domain.runOnOwner(target, () -> target.setAllowFlight(enable));
        domain.send(target, enable ? TranslationKey.TOOLKIT_FLY_ON : TranslationKey.TOOLKIT_FLY_OFF);
        if (!source.getSender().equals(target)) {
            domain.send(source.getSender(), enable ? TranslationKey.TOOLKIT_FLY_ON : TranslationKey.TOOLKIT_FLY_OFF);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.playerNames(args, 0);
    }
}
