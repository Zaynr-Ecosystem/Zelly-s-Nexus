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
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class ReplyCommand extends ToolkitCommand {

    public ReplyCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "reply", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_REPLY);
            return;
        }
        UUID locked = data.rtoggle.get(player.getUniqueId());
        UUID last = locked != null ? locked : data.lastMessager.get(player.getUniqueId());
        Player target = last != null && Bukkit.getServer() != null ? Bukkit.getPlayer(last) : null;
        if (target == null) {
            domain.send(player, TranslationKey.TOOLKIT_NO_REPLY);
            return;
        }
        if (!dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(target)) {
            domain.send(player, TranslationKey.AUTH_TARGET_NOT_AUTHENTICATED, target.getName());
            return;
        }
        if (domain.refusedByIgnore(player, target.getUniqueId(), target.getName())) {
            return;
        }
        if (data.msgToggle.getOrDefault(target.getUniqueId(), false)) {
            return;
        }
        String text = String.join(" ", args);
        domain.send(target, TranslationKey.TOOLKIT_MSG_RECEIVED, player.getName(), text);
        domain.send(player, TranslationKey.TOOLKIT_MSG_SENT, target.getName(), text);
        data.lastMessager.put(target.getUniqueId(), player.getUniqueId());
        for (Player online : domain.authedOnlinePlayers()) {
            if (!online.equals(player) && !online.equals(target) && data.socialSpy.getOrDefault(online.getUniqueId(), false)) {
                domain.send(online, TranslationKey.TOOLKIT_MSG_RECEIVED, player.getName() + " -> " + target.getName(), text);
            }
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
