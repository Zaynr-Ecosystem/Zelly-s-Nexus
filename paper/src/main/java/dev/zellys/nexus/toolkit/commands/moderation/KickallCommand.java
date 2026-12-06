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
package dev.zellys.nexus.toolkit.commands.moderation;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.entity.Player;

public final class KickallCommand extends ToolkitCommand {

    public KickallCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "kickall", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        String reason = args.length > 0 ? String.join(" ", args) : domain.translator().get(TranslationKey.TOOLKIT_DEFAULT_KICK_REASON);
        for (Player p : domain.onlinePlayers()) {
            if (!p.equals(source.getSender())) {
                domain.runOnOwner(p, () -> p.kick(net.kyori.adventure.text.Component.text(reason)));
            }
        }
        domain.send(source.getSender(), TranslationKey.TOOLKIT_KICKED_ALL, reason);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
