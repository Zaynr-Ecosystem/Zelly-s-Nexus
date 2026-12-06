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

public final class ShowKitCommand extends KitSubcommand {

    public ShowKitCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "showkit", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_KIT, "showkit");
            return;
        }
        ToolkitData.Kit kit = data.kits.get(args[0].toLowerCase());
        if (kit == null) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_KIT_NOT_FOUND, args[0]);
            return;
        }
        domain.send(source.getSender(), TranslationKey.TOOLKIT_KIT_SHOW, kit.name(), kit.items().length);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.startingWith(List.copyOf(data.kits.keySet()), args, 0);
    }
}
