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
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;

public final class UnbanCommand extends ModerationCommand {

    public UnbanCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "unban");
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_TARGET, "unban <player>");
            return;
        }
        BanService service = banService(source);
        if (service == null) {
            return;
        }
        if (args[0].matches("[0-9a-fA-F.:]+") && args[0].matches(".*[.:].*")) {
            service.unbanIp(args[0], source.getSender());
            return;
        }
        service.unban(args[0], source.getSender());
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1 && org.bukkit.Bukkit.getServer() != null) {
            BanService service = banService(source);
            java.util.List<String> banned = service != null ? service.bannedNames() : List.of();
            return domain.startingWith(banned, args, 0);
        }
        return List.of();
    }
}
