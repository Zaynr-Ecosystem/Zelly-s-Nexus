/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.toolkit.commands.teleport;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;

public final class DelWarpCommand extends ToolkitCommand {

    public DelWarpCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "delwarp", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_WARP, "delwarp");
            return;
        }
        String name = args[0].toLowerCase();
        if (domain.plugin() != null && domain.plugin().warps() != null) {
            boolean del = domain.plugin().warps().deleteWarp(name);
            if (del) {
                domain.send(source.getSender(), TranslationKey.TOOLKIT_WARP_DELETED, name);
            } else {
                domain.send(source.getSender(), TranslationKey.WARPS_NOT_FOUND, name);
            }
            return;
        }
        if (data.warpsData.remove(name) != null) {
            data.saveWarps();
            domain.send(source.getSender(), TranslationKey.TOOLKIT_WARP_DELETED, name);
        } else {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_NO_WARP, name);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (domain.plugin() != null && domain.plugin().warps() != null) {
            return domain.startingWith(domain.plugin().warps().getAllWarps().keySet(), args, 0);
        }
        return domain.startingWith(List.copyOf(data.warpsData.keySet()), args, 0);
    }
}
