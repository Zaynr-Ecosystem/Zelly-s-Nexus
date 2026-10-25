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
import org.bukkit.command.CommandSender;

public final class SeenCommand extends ToolkitCommand {

    public SeenCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "seen", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length < 1) {
            domain.send(sender, TranslationKey.TOOLKIT_USAGE_TARGET, "seen");
            return;
        }
        if (domain.findPlayer(args[0]) != null) {
            domain.send(sender, TranslationKey.TOOLKIT_SEEN, args[0], "0s");
            return;
        }
        Long last = null;
        for (Map.Entry<UUID, Long> entry : data.lastSeen.entrySet()) {
            String name = Bukkit.getServer() != null ? Bukkit.getOfflinePlayer(entry.getKey()).getName() : null;
            if (name != null && name.equalsIgnoreCase(args[0])) {
                last = entry.getValue();
            }
        }
        if (last == null) {
            domain.send(sender, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        domain.send(sender, TranslationKey.TOOLKIT_SEEN, args[0], formatElapsed(System.currentTimeMillis() - last));
    }

    private static String formatElapsed(long millis) {
        long seconds = Math.max(0L, millis / 1000);
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        if (days > 0) return days + "d " + hours + "h";
        if (hours > 0) return hours + "h " + minutes + "m";
        if (minutes > 0) return minutes + "m " + secs + "s";
        return secs + "s";
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.playerNames(args, 0);
    }
}
