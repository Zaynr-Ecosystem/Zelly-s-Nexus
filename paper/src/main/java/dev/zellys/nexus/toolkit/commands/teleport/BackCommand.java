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
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public final class BackCommand extends ToolkitCommand {
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    public BackCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "back", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        Location back = data.backLocations.get(player.getUniqueId());
        if (back == null) {
            domain.send(player, TranslationKey.TOOLKIT_NO_BACK);
            return;
        }

        int cooldown = domain.plugin() != null && domain.plugin().config() != null && domain.plugin().config().toolkit() != null
                ? domain.plugin().config().toolkit().backCooldownSeconds() : 0;
        if (cooldown > 0 && !player.hasPermission("zn.toolkit.bypass.cooldown")) {
            long readyAt = cooldowns.getOrDefault(player.getUniqueId(), 0L) + cooldown * 1000L;
            long now = System.currentTimeMillis();
            if (now < readyAt) {
                long remaining = (readyAt - now + 999L) / 1000L;
                Messages.send(player, domain.translator(), TranslationKey.TOOLKIT_COOLDOWN, remaining);
                return;
            }
        }

        int warmup = domain.plugin() != null && domain.plugin().config() != null && domain.plugin().config().toolkit() != null
                ? domain.plugin().config().toolkit().teleportWarmupSeconds() : 0;
        boolean cancelMove = domain.plugin() != null && domain.plugin().config() != null && domain.plugin().config().toolkit() != null
                && domain.plugin().config().toolkit().cancelTeleportOnMove();
        boolean cancelDamage = domain.plugin() != null && domain.plugin().config() != null && domain.plugin().config().toolkit() != null
                && domain.plugin().config().toolkit().cancelTeleportOnDamage();

        if (warmup > 0 && !player.hasPermission("zn.toolkit.bypass.warmup")) {
            Messages.send(player, domain.translator(), TranslationKey.HOMES_TELEPORTING, domain.translator().get(TranslationKey.TOOLKIT_BACK_DESTINATION), warmup);
            dev.zellys.nexus.teleport.TeleportFeedback.warmup(domain.plugin(), player, warmup, cancelMove, cancelDamage,
                    () -> Messages.send(player, domain.translator(), TranslationKey.HOMES_TELEPORT_CANCELLED),
                    () -> executeTeleport(player, back));
            return;
        }
        executeTeleport(player, back);
    }

    private void executeTeleport(Player player, Location back) {
        dev.zellys.nexus.teleport.SafeLanding.teleport(domain.plugin(), player, back, success -> {
            if (Boolean.TRUE.equals(success)) {
                cooldowns.put(player.getUniqueId(), System.currentTimeMillis());
                domain.send(player, TranslationKey.TOOLKIT_BACK);
            }
        });
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
