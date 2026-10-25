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

public final class RenameHomeCommand extends ToolkitCommand {

    public RenameHomeCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "renamehome", false);
    }

    @SuppressWarnings("unchecked")
    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 2) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_RENAMEHOME);
            return;
        }
        String oldName = args[0].toLowerCase();
        String newName = args[1].toLowerCase();
        Object obj = data.homesData.get(player.getUniqueId().toString());
        if (obj instanceof Map<?, ?> m && m.containsKey(oldName)) {
            Map<String, Object> map = (Map<String, Object>) m;
            Location loc = (Location) map.remove(oldName);
            map.put(newName, loc);
            data.saveHomes();
            domain.send(player, TranslationKey.TOOLKIT_HOME_RENAMED, oldName, newName);
        } else {
            domain.send(player, TranslationKey.TOOLKIT_NO_HOME, oldName);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (!(source.getSender() instanceof Player p)) return List.of();
        Object obj = data.homesData.get(p.getUniqueId().toString());
        if (obj instanceof Map<?, ?> m) {
            return domain.startingWith(m.keySet().stream().map(Object::toString).toList(), args, 0);
        }
        return List.of();
    }
}
