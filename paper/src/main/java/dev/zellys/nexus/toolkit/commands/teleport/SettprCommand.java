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
package dev.zellys.nexus.toolkit.commands.teleport;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;

public final class SettprCommand extends ToolkitCommand {

    public SettprCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "settpr", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 2) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_SETTPR);
            return;
        }
        int min;
        int max;
        try {
            min = Integer.parseInt(args[0]);
            max = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_SETTPR);
            return;
        }
        data.setTprRange(min, max);
        domain.send(source.getSender(), TranslationKey.TOOLKIT_TP_RANDOM_SET, data.tprRange().min(), data.tprRange().max());
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
