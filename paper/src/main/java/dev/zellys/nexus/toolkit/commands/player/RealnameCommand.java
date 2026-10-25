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
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;

public final class RealnameCommand extends ToolkitCommand {

    public RealnameCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "realname", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_REALNAME);
            return;
        }
        String query = args[0].toLowerCase();
        for (Map.Entry<UUID, String> entry : data.nicknames.entrySet()) {
            if (entry.getValue().toLowerCase().contains(query)) {
                String real = Bukkit.getServer() != null ? Bukkit.getOfflinePlayer(entry.getKey()).getName() : entry.getKey().toString();
                domain.send(source.getSender(), TranslationKey.TOOLKIT_REALNAME, entry.getValue(), real != null ? real : "unknown");
                return;
            }
        }
        domain.send(source.getSender(), TranslationKey.TOOLKIT_PLAYER_OFFLINE);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.playerNames(args, 0);
    }
}
