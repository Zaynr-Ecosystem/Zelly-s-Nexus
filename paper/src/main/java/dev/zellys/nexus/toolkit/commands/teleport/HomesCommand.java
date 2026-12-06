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

public final class HomesCommand extends ToolkitCommand {

    public HomesCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "homes", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (domain.plugin() != null && domain.plugin().homes() != null) {
            dev.zellys.nexus.homes.HomesDialog.show(domain.plugin(), player, domain.plugin().homes(), dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU);
            return;
        }
        Object obj = data.homesData.get(player.getUniqueId().toString());
        if (obj instanceof Map<?, ?> m && !m.isEmpty()) {
            domain.send(player, TranslationKey.TOOLKIT_HOME_LIST, String.join(", ", m.keySet().stream().map(Object::toString).toList()));
        } else {
            domain.send(player, TranslationKey.TOOLKIT_HOME_NONE);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
