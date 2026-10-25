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
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;

public final class SetHomeCommand extends ToolkitCommand {

    public SetHomeCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "sethome", false);
    }

    @SuppressWarnings("unchecked")
    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        String name = args.length > 0 ? args[0].toLowerCase() : "home";
        if (domain.plugin() != null && domain.plugin().homes() != null) {
            boolean set = domain.plugin().homes().setHome(player, name);
            if (set) {
                domain.send(player, TranslationKey.TOOLKIT_HOME_SET, name);
            } else {
                int max = domain.plugin().homes().getMaxHomes(player);
                domain.send(player, TranslationKey.HOMES_LIMIT_REACHED, domain.plugin().homes().getHomes(player.getUniqueId()).size(), max);
            }
            return;
        }
        data.homesData.compute(player.getUniqueId().toString(), (k, v) -> {
            Map<String, Object> map = v instanceof Map ? (Map<String, Object>) v : new ConcurrentHashMap<>();
            map.put(name, player.getLocation());
            return map;
        });
        data.saveHomes();
        domain.send(player, TranslationKey.TOOLKIT_HOME_SET, name);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
