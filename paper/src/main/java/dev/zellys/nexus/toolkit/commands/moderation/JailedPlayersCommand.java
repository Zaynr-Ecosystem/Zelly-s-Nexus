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
package dev.zellys.nexus.toolkit.commands.moderation;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.Bukkit;

public final class JailedPlayersCommand extends ToolkitCommand {

    public JailedPlayersCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "jailedplayers", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (data.jailed.isEmpty()) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_JAIL_PLAYERS, "none");
            return;
        }
        List<String> names = data.jailed.keySet().stream()
                .map(u -> Bukkit.getServer() != null ? Bukkit.getOfflinePlayer(u).getName() : u.toString())
                .filter(n -> n != null)
                .toList();
        domain.send(source.getSender(), TranslationKey.TOOLKIT_JAIL_PLAYERS, String.join(", ", names));
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
