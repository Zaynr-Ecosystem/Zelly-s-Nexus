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
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

public final class RtpCommand extends ToolkitCommand {
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    public RtpCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "rtp", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        int cooldown = domain.plugin() != null && domain.plugin().config() != null && domain.plugin().config().toolkit() != null
                ? domain.plugin().config().toolkit().rtpCooldownSeconds() : 0;
        if (cooldown > 0 && !player.hasPermission("zn.toolkit.bypass.cooldown")) {
            long readyAt = cooldowns.getOrDefault(player.getUniqueId(), 0L) + cooldown * 1000L;
            long now = System.currentTimeMillis();
            if (now < readyAt) {
                long remaining = (readyAt - now + 999L) / 1000L;
                Messages.send(player, domain.translator(), TranslationKey.TOOLKIT_COOLDOWN, remaining);
                return;
            }
        }
        World world = player.getWorld();
        ToolkitData.TprRange range = data.tprRange();
        int min = Math.min(range.min(), range.max());
        int max = Math.max(range.min(), range.max());
        int span = Math.max(1, max - min);
        int x = min + ThreadLocalRandom.current().nextInt(span);
        int z = min + ThreadLocalRandom.current().nextInt(span);
        int warmup = domain.plugin() != null && domain.plugin().config() != null && domain.plugin().config().toolkit() != null
                ? domain.plugin().config().toolkit().teleportWarmupSeconds() : 0;
        boolean cancelMove = domain.plugin() != null && domain.plugin().config() != null && domain.plugin().config().toolkit() != null
                && domain.plugin().config().toolkit().cancelTeleportOnMove();
        boolean cancelDamage = domain.plugin() != null && domain.plugin().config() != null && domain.plugin().config().toolkit() != null
                && domain.plugin().config().toolkit().cancelTeleportOnDamage();
        float yaw = player.getLocation().getYaw();
        float pitch = player.getLocation().getPitch();
        Location probe = new Location(world, x + 0.5, 64.0, z + 0.5);
        Runnable resolveAndTeleport = () -> {
            int y = world.getHighestBlockYAt(x, z);
            Location target = new Location(world, x + 0.5, y + 1.0, z + 0.5, yaw, pitch);
            domain.runOnOwner(player, () -> {
                if (!player.isOnline()) {
                    return;
                }
                if (warmup > 0 && !player.hasPermission("zn.toolkit.bypass.warmup")) {
                    Messages.send(player, domain.translator(), TranslationKey.HOMES_TELEPORTING, "RTP", warmup);
                    dev.zellys.nexus.teleport.TeleportFeedback.warmup(domain.plugin(), player, warmup, cancelMove, cancelDamage,
                            () -> Messages.send(player, domain.translator(), TranslationKey.HOMES_TELEPORT_CANCELLED),
                            () -> executeTeleport(player, target, x, y, z));
                    return;
                }
                executeTeleport(player, target, x, y, z);
            });
        };
        if (domain.plugin() != null && domain.plugin().getServer() != null && domain.plugin().getServer().getRegionScheduler() != null) {
            dev.zellys.nexus.thread.ThreadRouter.region(domain.plugin(), probe, resolveAndTeleport);
        } else {
            resolveAndTeleport.run();
        }
    }

    private void executeTeleport(Player player, Location target, int x, int y, int z) {
        AsyncFailures.logged(player.teleportAsync(target).thenAccept(ok -> {
            if (Boolean.TRUE.equals(ok)) {
                cooldowns.put(player.getUniqueId(), System.currentTimeMillis());
                dev.zellys.nexus.teleport.TeleportFeedback.arrive(domain.plugin(), target);
                domain.send(player, TranslationKey.TOOLKIT_TP_RANDOM, x, y, z);
            }
        }));
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
