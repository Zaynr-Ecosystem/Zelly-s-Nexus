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
import org.bukkit.entity.Player;

public final class TpahereCommand extends ToolkitCommand {

    public TpahereCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "tpahere", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_TARGET, "tpahere");
            return;
        }
        Player target = domain.findPlayer(args[0]);
        if (target == null) {
            domain.send(player, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        if (!data.tpToggles.getOrDefault(target.getUniqueId(), true)) {
            domain.send(player, TranslationKey.TOOLKIT_TP_DISABLED, target.getName());
            return;
        }
        data.tpaRequests.put(target.getUniqueId(), new ToolkitData.TpaRequest(player.getUniqueId(), target.getUniqueId(), true, System.currentTimeMillis()));
        domain.send(player, TranslationKey.TOOLKIT_REQUEST_SENT, target.getName());
        domain.send(target, TranslationKey.TOOLKIT_REQUEST_HERE, player.getName());
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.playerNames(args, 0);
    }
}
