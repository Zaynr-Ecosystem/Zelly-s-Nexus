/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY. See the LICENSE file at the root of this repository.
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
import org.bukkit.entity.Player;

public final class DelHomeCommand extends ToolkitCommand {

    public DelHomeCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "delhome", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_HOME, "delhome");
            return;
        }
        String name = args[0].toLowerCase();
        if (domain.plugin() != null && domain.plugin().homes() != null) {
            boolean del = domain.plugin().homes().deleteHome(player.getUniqueId(), name);
            if (del) {
                domain.send(player, TranslationKey.TOOLKIT_HOME_DELETED, name);
            } else {
                domain.send(player, TranslationKey.TOOLKIT_NO_HOME, name);
            }
            return;
        }
        Object obj = data.homesData.get(player.getUniqueId().toString());
        if (obj instanceof Map<?, ?> m && m.containsKey(name)) {
            m.remove(name);
            data.saveHomes();
            domain.send(player, TranslationKey.TOOLKIT_HOME_DELETED, name);
        } else {
            domain.send(player, TranslationKey.TOOLKIT_NO_HOME, name);
        }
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
