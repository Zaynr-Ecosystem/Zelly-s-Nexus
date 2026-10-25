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
package dev.zellys.nexus.toolkit.commands.player;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class VanishCommand extends ToolkitCommand {

    public VanishCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "vanish", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        boolean vanished = data.vanished.merge(player.getUniqueId(), true, (old, unused) -> !old);
        if (Bukkit.getServer() != null) {
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (!other.equals(player)) {
                    if (vanished) {
                        other.hidePlayer(domain.plugin(), player);
                    } else {
                        other.showPlayer(domain.plugin(), player);
                    }
                }
            }
        }
        domain.send(player, vanished ? TranslationKey.TOOLKIT_VANISH_ON : TranslationKey.TOOLKIT_VANISH_OFF);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return domain.startingWith(List.of("on", "off"), args, 0);
        }
        return List.of();
    }
}
