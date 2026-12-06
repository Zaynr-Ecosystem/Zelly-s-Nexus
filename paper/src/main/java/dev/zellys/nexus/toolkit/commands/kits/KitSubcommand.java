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
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

/** A kit command: it answers "module disabled" while the kits module is switched off. */
public abstract class KitSubcommand extends ToolkitCommand {
    protected KitSubcommand(DomainCommands domain, ToolkitData data, String name, boolean allowConsole) {
        super(domain, data, name, allowConsole);
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        var plugin = domain.plugin();
        if (plugin != null && plugin.config() != null && !plugin.config().isModuleEnabled("kits")) {
            domain.send(source.getSender(), TranslationKey.CMD_MODULE_DISABLED, domain.translator().getModuleTitle("kits"));
            return;
        }
        super.execute(source, args);
    }
}
