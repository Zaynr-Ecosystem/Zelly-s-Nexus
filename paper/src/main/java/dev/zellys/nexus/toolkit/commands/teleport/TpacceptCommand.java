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
import dev.zellys.nexus.toolkit.commands.TeleportCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class TpacceptCommand extends ToolkitCommand {

    public TpacceptCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "tpaccept", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        ToolkitData.TpaRequest req = data.tpaRequests.remove(player.getUniqueId());
        if (req == null) {
            domain.send(player, TranslationKey.TOOLKIT_NO_REQUEST);
            return;
        }
        if (domain instanceof TeleportCommands tc && tc.expired(req)) {
            domain.send(player, TranslationKey.TOOLKIT_REQUEST_EXPIRED);
            return;
        }
        Player sender = Bukkit.getServer() != null ? Bukkit.getPlayer(req.sender()) : null;
        if (sender == null) {
            domain.send(player, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        if (req.here()) {
            player.teleportAsync(sender.getLocation()).thenAccept(ok -> {
                if (Boolean.TRUE.equals(ok)) {
                    domain.send(player, TranslationKey.TOOLKIT_REQUEST_ACCEPTED);
                    domain.send(sender, TranslationKey.TOOLKIT_REQUEST_ACCEPTED);
                }
            });
        } else {
            sender.teleportAsync(player.getLocation()).thenAccept(ok -> {
                if (Boolean.TRUE.equals(ok)) {
                    domain.send(player, TranslationKey.TOOLKIT_REQUEST_ACCEPTED);
                    domain.send(sender, TranslationKey.TOOLKIT_REQUEST_ACCEPTED);
                }
            });
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
