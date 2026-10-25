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
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public final class HomeCommand extends ToolkitCommand {

    public HomeCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "home", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        String name = args.length > 0 ? args[0].toLowerCase() : "home";
        if (domain.plugin() != null && domain.plugin().homes() != null) {
            dev.zellys.nexus.homes.HomeRecord home = domain.plugin().homes().getHome(player.getUniqueId(), name);
            if (home == null) {
                domain.send(player, TranslationKey.TOOLKIT_NO_HOME, name);
                return;
            }
            domain.plugin().homes().teleportToHome(player, home);
            return;
        }
        Object userObj = data.homesData.get(player.getUniqueId().toString());
        if (!(userObj instanceof Map<?, ?> homes) || homes.isEmpty()) {
            domain.send(player, TranslationKey.TOOLKIT_HOME_NONE);
            return;
        }
        Object raw = homes.get(name);
        if (!(raw instanceof Location loc)) {
            domain.send(player, TranslationKey.TOOLKIT_NO_HOME, name);
            return;
        }
        player.teleportAsync(loc).thenAccept(ok -> {
            if (Boolean.TRUE.equals(ok)) {
                dev.zellys.nexus.teleport.TeleportFeedback.arrive(domain.plugin(), loc);
                domain.send(player, TranslationKey.TOOLKIT_HOME_TELEPORT, name);
            }
        });
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (!(source.getSender() instanceof Player p)) return List.of();
        Object obj = data.homesData.get(p.getUniqueId().toString());
        if (domain.plugin() != null && domain.plugin().homes() != null) {
            return domain.startingWith(domain.plugin().homes().getHomes(p.getUniqueId()).keySet(), args, 0);
        }
        if (obj instanceof Map<?, ?> m) {
            return domain.startingWith(m.keySet().stream().map(Object::toString).toList(), args, 0);
        }
        return List.of();
    }
}
