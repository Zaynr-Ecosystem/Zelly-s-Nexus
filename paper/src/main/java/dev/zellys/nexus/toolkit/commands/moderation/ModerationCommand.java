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

import dev.zellys.nexus.ban.BanService;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.jetbrains.annotations.Nullable;

abstract class ModerationCommand extends ToolkitCommand {

    protected ModerationCommand(DomainCommands domain, ToolkitData data, String name) {
        super(domain, data, name, true);
    }

    protected @Nullable BanService banService(CommandSourceStack source) {
        BanService service = domain instanceof dev.zellys.nexus.toolkit.commands.ModerationCommands mod
                ? mod.banService()
                : (domain.plugin() != null ? domain.plugin().bans() : null);
        if (service == null) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_BAN_DISABLED);
        }
        return service;
    }
}
