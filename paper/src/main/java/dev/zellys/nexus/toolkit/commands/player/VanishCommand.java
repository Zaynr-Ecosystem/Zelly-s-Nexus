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
                    domain.runOnOwner(other, () -> {
                        if (!other.isOnline() || !player.isOnline()) {
                            return;
                        }
                        if (vanished) {
                            other.hidePlayer(domain.plugin(), player);
                        } else {
                            other.showPlayer(domain.plugin(), player);
                        }
                    });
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
