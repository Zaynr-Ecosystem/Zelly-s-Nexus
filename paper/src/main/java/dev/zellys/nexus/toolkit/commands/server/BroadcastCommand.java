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
package dev.zellys.nexus.toolkit.commands.server;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.Bukkit;

public final class BroadcastCommand extends ToolkitCommand {

    public BroadcastCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "broadcast", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 1) {
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_BROADCAST);
            return;
        }
        String message = String.join(" ", args);
        if (Bukkit.getServer() != null) {
            var component = net.kyori.adventure.text.Component.text(message);
            for (var p : Bukkit.getOnlinePlayers()) {
                if (dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(p)) {
                    p.sendMessage(component);
                }
            }
            Bukkit.getConsoleSender().sendMessage(component);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
