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

public final class KitsCommand extends KitSubcommand {

    public KitsCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "kits", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (data.kits.isEmpty()) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_KIT_NONE);
            return;
        }
        domain.send(source.getSender(), TranslationKey.TOOLKIT_KIT_LIST, String.join(", ", data.kits.keySet()));
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
