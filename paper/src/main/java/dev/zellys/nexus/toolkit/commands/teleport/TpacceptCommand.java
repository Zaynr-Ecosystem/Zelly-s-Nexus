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

import dev.zellys.nexus.thread.AsyncFailures;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.TeleportCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class TpacceptCommand extends ToolkitCommand {

    public TpacceptCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "tpaccept", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        accept(domain, data, (Player) source.getSender());
    }

    /** Accepts the pending request of {@code player}; also used by /zn tpauto. */
    static void accept(DomainCommands domain, ToolkitData data, Player player) {
        ToolkitData.TpaRequest req = data.tpaRequests.remove(player.getUniqueId());
        if (req == null) {
            domain.send(player, TranslationKey.TOOLKIT_NO_REQUEST);
            return;
        }
        if (domain instanceof TeleportCommands tc && tc.expired(req)) {
            domain.send(player, TranslationKey.TOOLKIT_REQUEST_EXPIRED);
            return;
        }
        Player sender = Bukkit.getServer() != null ? Bukkit.getPlayer(req.sender()) : null;
        if (sender == null) {
            domain.send(player, TranslationKey.TOOLKIT_PLAYER_OFFLINE);
            return;
        }
        if (!dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(sender)) {
            domain.send(player, TranslationKey.AUTH_TARGET_NOT_AUTHENTICATED, sender.getName());
            return;
        }
        if (req.here()) {
            domain.runOnOwner(sender, () -> {
                if (!sender.isOnline() || !player.isOnline()) {
                    return;
                }
                org.bukkit.Location dest = sender.getLocation();
                domain.runOnOwner(player, () -> AsyncFailures.logged(player.teleportAsync(dest).thenAccept(ok -> notifyAccepted(domain, ok, player, sender))));
            });
        } else {
            org.bukkit.Location dest = player.getLocation();
            domain.runOnOwner(sender, () -> {
                if (!sender.isOnline()) {
                    return;
                }
                AsyncFailures.logged(sender.teleportAsync(dest).thenAccept(ok -> notifyAccepted(domain, ok, player, sender)));
            });
        }
    }

    private static void notifyAccepted(DomainCommands domain, Boolean ok, Player player, Player sender) {
        if (Boolean.TRUE.equals(ok)) {
            domain.runOnOwner(player, () -> domain.send(player, TranslationKey.TOOLKIT_REQUEST_ACCEPTED));
            domain.runOnOwner(sender, () -> domain.send(sender, TranslationKey.TOOLKIT_REQUEST_ACCEPTED));
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
