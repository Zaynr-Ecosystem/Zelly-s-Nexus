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
package dev.zellys.nexus.teleport;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.thread.ThreadRouter;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;

public final class TeleportFeedback {
    private static final boolean HAS_REGISTRIES = java.util.ServiceLoader
            .load(io.papermc.paper.registry.RegistryAccess.class)
            .findFirst()
            .isPresent();
    private static final int RING_POINTS = 24;
    private static final double RING_RADIUS = 1.2;
    private static final long PULSE_TICKS = 5L;

    private TeleportFeedback() {
    }

    public static void warmup(ZellysNexus plugin, Player player, int seconds, boolean cancelOnMove,
                              boolean cancelOnDamage, Runnable onCancel, Runnable onComplete) {
        if (HAS_REGISTRIES) {
            player.playSound(player.getLocation(), Sound.BLOCK_BEACON_AMBIENT, 1.0f, 1.5f);
        }
        pulse(plugin, player, player.getLocation().clone(), player.getHealth(), cancelOnMove, cancelOnDamage,
                0L, (long) seconds * 20L, onCancel, onComplete);
    }

    public static void arrive(ZellysNexus plugin, Location target) {
        if (plugin == null || target == null || target.getWorld() == null || !HAS_REGISTRIES) {
            return;
        }
        ThreadRouter.region(plugin, target, () -> {
            World world = target.getWorld();
            for (int i = 0; i < RING_POINTS; i++) {
                double angle = 2 * Math.PI * i / RING_POINTS;
                Location p = target.clone().add(Math.cos(angle) * RING_RADIUS, 0.15, Math.sin(angle) * RING_RADIUS);
                world.spawnParticle(Particle.PORTAL, p, 1, 0, 0.3, 0, 0.0);
                world.spawnParticle(Particle.REVERSE_PORTAL, p, 1, 0, 0.3, 0, 0.0);
            }
            world.playSound(target, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
        });
    }

    /** Countdown above the hotbar for every warmup, with how to cancel it. */
    private static void progress(ZellysNexus plugin, Player player, TranslationKey key, Object... values) {
        if (plugin == null) {
            return;
        }
        try {
            if (plugin.getConfig().getBoolean("teleport-action-bar", true)) {
                player.sendActionBar(Messages.of(plugin.translator(), key, values));
            }
        } catch (IllegalArgumentException configNotLoaded) {
            // a plugin without a data folder has no config to read: no countdown
        }
    }

    private static void pulse(ZellysNexus plugin, Player player, Location start, double startHealth,
                              boolean cancelOnMove, boolean cancelOnDamage, long elapsed, long total,
                              Runnable onCancel, Runnable onComplete) {
        if (!player.isOnline()) {
            return;
        }
        Location now = player.getLocation();
        boolean moved = Math.hypot(now.getX() - start.getX(), now.getZ() - start.getZ()) > 0.15
                || now.getBlockY() != start.getBlockY();
        boolean hurt = player.getHealth() < startHealth;
        if ((cancelOnMove && moved) || (cancelOnDamage && hurt)) {
            if (HAS_REGISTRIES) {
                player.playSound(now, Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.5f);
            }
            onCancel.run();
            return;
        }
        if (elapsed >= total) {
            progress(plugin, player, TranslationKey.TELEPORT_PROGRESS_DONE);
            onComplete.run();
            return;
        }
        if (elapsed % 20L == 0) {
            TranslationKey key = cancelOnMove && cancelOnDamage ? TranslationKey.TELEPORT_PROGRESS_BOTH
                    : cancelOnMove ? TranslationKey.TELEPORT_PROGRESS_MOVE
                    : cancelOnDamage ? TranslationKey.TELEPORT_PROGRESS_DAMAGE : TranslationKey.TELEPORT_PROGRESS;
            progress(plugin, player, key, (total - elapsed) / 20L);
        }
        if (HAS_REGISTRIES) {
            World world = player.getWorld();
            Location center = now.clone().add(0, 0.15, 0);
            for (int i = 0; i < RING_POINTS; i++) {
                double angle = 2 * Math.PI * i / RING_POINTS;
                world.spawnParticle(Particle.PORTAL,
                        center.clone().add(Math.cos(angle) * RING_RADIUS, 0, Math.sin(angle) * RING_RADIUS), 1, 0, 0, 0, 0.0);
            }
            double height = (elapsed % 20L) / 20.0 * 2.0;
            for (int strand = 0; strand < 2; strand++) {
                double angle = elapsed / 4.0 + strand * Math.PI;
                world.spawnParticle(Particle.END_ROD,
                        center.clone().add(Math.cos(angle) * RING_RADIUS, height, Math.sin(angle) * RING_RADIUS), 1, 0, 0, 0, 0.0);
            }
            if (elapsed > 0 && elapsed % 20L == 0) {
                float pitch = Math.min(2.0f, 1.0f + 0.3f * (elapsed / 20L - 1));
                player.playSound(now, Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, pitch);
            }
        }
        ThreadRouter.ownerLater(plugin, player, PULSE_TICKS, () -> pulse(plugin, player, start, startHealth,
                cancelOnMove, cancelOnDamage, elapsed + PULSE_TICKS, total, onCancel, onComplete));
    }
}