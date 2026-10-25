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
import java.util.UUID;
import org.bukkit.entity.Player;

public final class TpacancelCommand extends ToolkitCommand {

    public TpacancelCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "tpacancel", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        UUID targetId = null;
        for (var entry : data.tpaRequests.entrySet()) {
            if (entry.getValue().sender().equals(player.getUniqueId())) {
                targetId = entry.getKey();
                break;
            }
        }
        if (targetId == null) {
            domain.send(player, TranslationKey.TOOLKIT_NO_REQUEST);
            return;
        }
        data.tpaRequests.remove(targetId);
        domain.send(player, TranslationKey.TOOLKIT_REQUEST_CANCELLED);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
