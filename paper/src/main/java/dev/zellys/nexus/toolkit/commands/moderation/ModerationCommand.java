/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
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
        BanService service = domain.plugin() != null ? domain.plugin().bans() : null;
        if (service == null) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_BAN_DISABLED);
        }
        return service;
    }
}
