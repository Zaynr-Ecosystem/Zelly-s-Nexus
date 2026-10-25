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
import org.bukkit.Location;
import org.bukkit.entity.Player;

public final class ToggleJailCommand extends ToolkitCommand {

    public ToggleJailCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "togglejail", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_JAIL, "togglejail <player> [jail]");
            return;
        }
        Player target = domain.findPlayer(args[0]);
        if (target == null) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        if (data.jailed.containsKey(target.getUniqueId())) {
            data.jailed.remove(target.getUniqueId());
            domain.send(source.getSender(), TranslationKey.TOOLKIT_UNJAILED, target.getName());
        } else {
            String jailName = args.length > 1 ? args[1].toLowerCase() : (data.jails.keySet().isEmpty() ? null : data.jails.keySet().iterator().next());
            if (jailName == null || !data.jails.containsKey(jailName)) {
                domain.send(source.getSender(), TranslationKey.TOOLKIT_NO_JAIL, jailName != null ? jailName : "-");
                return;
            }
            Location loc = data.jails.get(jailName);
            data.jailed.put(target.getUniqueId(), jailName);
            target.teleportAsync(loc);
            domain.send(source.getSender(), TranslationKey.TOOLKIT_JAILED, target.getName(), jailName);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return args.length <= 1
                ? domain.playerNames(args, 0)
                : domain.startingWith(List.copyOf(data.jails.keySet()), args, 1);
    }
}
