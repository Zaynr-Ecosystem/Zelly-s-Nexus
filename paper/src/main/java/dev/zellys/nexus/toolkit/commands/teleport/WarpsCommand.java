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

public final class WarpsCommand extends ToolkitCommand {

    public WarpsCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "warps", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (source.getSender() instanceof org.bukkit.entity.Player player && domain.plugin() != null && domain.plugin().warps() != null) {
            dev.zellys.nexus.warps.WarpsDialog.show(domain.plugin(), player, domain.plugin().warps(), dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU);
            return;
        }
        if (data.warpsData.isEmpty()) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_WARP_NONE);
            return;
        }
        domain.send(source.getSender(), TranslationKey.TOOLKIT_WARP_LIST, String.join(", ", data.warpsData.keySet()));
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
