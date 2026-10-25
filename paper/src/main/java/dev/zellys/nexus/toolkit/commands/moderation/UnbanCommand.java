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
        service.unban(args[0], source.getSender());
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1 && org.bukkit.Bukkit.getServer() != null) {
            java.util.List<String> banned = org.bukkit.Bukkit.getBanList(org.bukkit.BanList.Type.NAME).getEntries().stream()
                    .map(org.bukkit.BanEntry::getTarget)
                    .toList();
            return domain.startingWith(banned, args, 0);
        }
        return List.of();
    }
}
