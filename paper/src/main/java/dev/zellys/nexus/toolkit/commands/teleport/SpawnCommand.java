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
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

public final class SpawnCommand extends ToolkitCommand {

    public SpawnCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "spawn", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        Location target = null;
        Object raw = data.spawnData.get(player.getWorld().getName());
        if (raw instanceof Location loc) {
            target = loc;
        } else if (!data.spawnData.isEmpty()) {
            Object first = data.spawnData.values().iterator().next();
            if (first instanceof Location loc) {
                target = loc;
            }
        }
        if (target == null) {
            World defaultWorld = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
            target = defaultWorld != null ? defaultWorld.getSpawnLocation() : player.getWorld().getSpawnLocation();
        }
        final Location destination = target;
        int warmup = domain.plugin() != null && domain.plugin().config() != null && domain.plugin().config().toolkit() != null
                ? domain.plugin().config().toolkit().teleportWarmupSeconds() : 0;
        boolean cancelMove = domain.plugin() != null && domain.plugin().config() != null && domain.plugin().config().toolkit() != null
                && domain.plugin().config().toolkit().cancelTeleportOnMove();
        boolean cancelDamage = domain.plugin() != null && domain.plugin().config() != null && domain.plugin().config().toolkit() != null
                && domain.plugin().config().toolkit().cancelTeleportOnDamage();

        if (warmup > 0 && !player.hasPermission("zn.toolkit.bypass.warmup")) {
            Messages.send(player, domain.translator(), TranslationKey.HOMES_TELEPORTING, "Spawn", warmup);
            dev.zellys.nexus.teleport.TeleportFeedback.warmup(domain.plugin(), player, warmup, cancelMove, cancelDamage,
                    () -> Messages.send(player, domain.translator(), TranslationKey.HOMES_TELEPORT_CANCELLED),
                    () -> executeTeleport(player, destination));
            return;
        }
        executeTeleport(player, destination);
    }

    private void executeTeleport(Player player, Location destination) {
        dev.zellys.nexus.teleport.SafeLanding.teleport(domain.plugin(), player, destination, ok -> {
            if (Boolean.TRUE.equals(ok)) {
                domain.send(player, TranslationKey.TOOLKIT_SPAWN_TELEPORT);
            }
        });
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
