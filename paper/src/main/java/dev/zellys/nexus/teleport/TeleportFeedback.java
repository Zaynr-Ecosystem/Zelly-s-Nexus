/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.teleport;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.thread.ThreadRouter;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;

public final class TeleportFeedback {
    private static final int RING_POINTS = 24;
    private static final double RING_RADIUS = 1.2;
    private static final long PULSE_TICKS = 5L;

    private TeleportFeedback() {
    }

    public static void warmup(ZellysNexus plugin, Player player, int seconds, boolean cancelOnMove,
                              boolean cancelOnDamage, Runnable onCancel, Runnable onComplete) {
        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_AMBIENT, 1.0f, 1.5f);
        pulse(plugin, player, player.getLocation().clone(), player.getHealth(), cancelOnMove, cancelOnDamage,
                0L, (long) seconds * 20L, onCancel, onComplete);
    }

    public static void arrive(ZellysNexus plugin, Location target) {
        if (plugin == null || target == null || target.getWorld() == null) {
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
            player.playSound(now, Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.5f);
            onCancel.run();
            return;
        }
        if (elapsed >= total) {
            onComplete.run();
            return;
        }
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
        ThreadRouter.ownerLater(plugin, player, PULSE_TICKS, () -> pulse(plugin, player, start, startHealth,
                cancelOnMove, cancelOnDamage, elapsed + PULSE_TICKS, total, onCancel, onComplete));
    }
}