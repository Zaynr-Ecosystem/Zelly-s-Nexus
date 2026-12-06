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

import dev.zellys.nexus.thread.AsyncFailures;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

public final class NearCommand extends ToolkitCommand {

    public NearCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "near", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        Location origin = player.getLocation();
        World originWorld = origin != null ? origin.getWorld() : null;
        if (origin == null || originWorld == null) {
            domain.send(player, TranslationKey.TOOLKIT_NEAR_NONE);
            return;
        }
        double radius = domain instanceof dev.zellys.nexus.toolkit.commands.PlayerCommands pc ? pc.nearRadius() : 100.0;
        double radiusSq = radius * radius;
        List<CompletableFuture<String>> futures = new ArrayList<>();
        for (Player other : domain.onlinePlayers()) {
            if (!other.equals(player)) {
                CompletableFuture<String> future = new CompletableFuture<>();
                futures.add(future);
                domain.runOnOwner(other, () -> {
                    if (other.isOnline() && originWorld != null && originWorld.equals(other.getWorld())
                            && other.getLocation().distanceSquared(origin) <= radiusSq) {
                        future.complete(other.getName());
                    } else {
                        future.complete(null);
                    }
                });
            }
        }
        if (futures.isEmpty()) {
            domain.send(player, TranslationKey.TOOLKIT_NEAR_NONE);
            return;
        }
        AsyncFailures.logged(CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).thenRun(() -> {
            List<String> nearby = new ArrayList<>();
            for (CompletableFuture<String> f : futures) {
                String name = f.join();
                if (name != null) {
                    nearby.add(name);
                }
            }
            domain.runOnOwner(player, () -> {
                if (!player.isOnline()) {
                    return;
                }
                if (nearby.isEmpty()) {
                    domain.send(player, TranslationKey.TOOLKIT_NEAR_NONE);
                } else {
                    domain.send(player, TranslationKey.TOOLKIT_NEAR, String.join(", ", nearby));
                }
            });
        }));
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return List.of();
    }
}
