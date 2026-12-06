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
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.thread.AsyncFailures;
import dev.zellys.nexus.thread.ThreadRouter;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * Teleports a player to a saved place only when someone can stand there: no lava, fire, void or solid rock around
 * the body. A nearby safe spot is used when the exact one is not (a home whose floor was dug away); when there is
 * none the player stays where they are and is told why, so a {@code /back} after a lava death cannot kill again.
 */
public final class SafeLanding {
    private static final Set<Material> BODY_HAZARDS = EnumSet.of(
            Material.LAVA, Material.FIRE, Material.SOUL_FIRE, Material.CAMPFIRE, Material.SOUL_CAMPFIRE,
            Material.POWDER_SNOW, Material.COBWEB, Material.SWEET_BERRY_BUSH, Material.CACTUS, Material.WITHER_ROSE,
            Material.END_PORTAL, Material.END_GATEWAY, Material.NETHER_PORTAL);
    private static final Set<Material> FLOOR_HAZARDS = EnumSet.of(
            Material.LAVA, Material.FIRE, Material.SOUL_FIRE, Material.MAGMA_BLOCK, Material.CAMPFIRE,
            Material.SOUL_CAMPFIRE, Material.CACTUS, Material.POWDER_SNOW);

    private SafeLanding() {
    }

    /** What the search needs to know about the world; a fake in unit tests, the real blocks in the server. */
    public interface Probe {
        Material type(int x, int y, int z);

        boolean passable(int x, int y, int z);

        int minY();

        int maxY();
    }

    /**
     * Teleports {@code player} to {@code target} or to the closest safe spot, and reports whether it happened.
     * Falls back to a plain teleport when the option is off or the plugin has no settings loaded.
     */
    public static void teleport(ZellysNexus plugin, Player player, Location target, Consumer<Boolean> done) {
        NexusConfig.ToolkitSettings settings = plugin != null && plugin.config() != null ? plugin.config().toolkit() : null;
        if (settings == null || !settings.safeLanding() || target.getWorld() == null) {
            AsyncFailures.logged(player.teleportAsync(target).thenAccept(done));
            return;
        }
        AsyncFailures.logged(find(plugin, target, settings.safeLandingRadius()).thenAccept(spot -> {
            if (spot.isEmpty()) {
                ThreadRouter.owner(plugin, player, () -> Messages.send(player, plugin.translator(), TranslationKey.TELEPORT_NO_SAFE_SPOT));
                done.accept(false);
                return;
            }
            AsyncFailures.logged(player.teleportAsync(spot.get()).thenAccept(done));
        }));
    }

    private static CompletableFuture<Optional<Location>> find(ZellysNexus plugin, Location target, int radius) {
        World world = target.getWorld();
        CompletableFuture<Optional<Location>> result = new CompletableFuture<>();
        world.getChunkAtAsync(target).thenAccept(chunk -> ThreadRouter.region(plugin, target, () -> {
            try {
                Probe probe = worldProbe(world);
                result.complete(search(probe, target.getBlockX(), target.getBlockY(), target.getBlockZ(), radius)
                        .map(p -> sameBlock(p, target) ? target : new Location(world, p[0] + 0.5, p[1], p[2] + 0.5, target.getYaw(), target.getPitch())));
            } catch (RuntimeException e) {
                result.completeExceptionally(e);
            }
        })).exceptionally(e -> {
            result.completeExceptionally(e);
            return null;
        });
        return result;
    }

    /** The exact saved position is kept (not snapped to a block centre) when its own block is already safe. */
    private static boolean sameBlock(int[] spot, Location target) {
        return spot[0] == target.getBlockX() && spot[1] == target.getBlockY() && spot[2] == target.getBlockZ();
    }

    private static Probe worldProbe(World world) {
        return new Probe() {
            @Override
            public Material type(int x, int y, int z) {
                return world.getBlockAt(x, y, z).getType();
            }

            @Override
            public boolean passable(int x, int y, int z) {
                Block block = world.getBlockAt(x, y, z);
                return block.isPassable();
            }

            @Override
            public int minY() {
                return world.getMinHeight();
            }

            @Override
            public int maxY() {
                return world.getMaxHeight();
            }
        };
    }

    /** The feet position {x, y, z} of the safe spot closest to the target, or empty when none lies within {@code radius}. */
    public static Optional<int[]> search(Probe probe, int x, int y, int z, int radius) {
        int range = Math.max(0, radius);
        for (int distance = 0; distance <= range; distance++) {
            for (int dy = -distance; dy <= distance; dy++) {
                for (int dx = -distance; dx <= distance; dx++) {
                    for (int dz = -distance; dz <= distance; dz++) {
                        if (Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) == distance
                                && isSafe(probe, x + dx, y + dy, z + dz)) {
                            return Optional.of(new int[] {x + dx, y + dy, z + dz});
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }

    /** Whether a player can stand with the feet in this block: air to breathe, a floor that holds and does not hurt. */
    public static boolean isSafe(Probe probe, int x, int y, int z) {
        if (y - 1 < probe.minY() || y + 1 >= probe.maxY()) {
            return false;
        }
        Material feet = probe.type(x, y, z);
        Material head = probe.type(x, y + 1, z);
        Material floor = probe.type(x, y - 1, z);
        if (BODY_HAZARDS.contains(feet) || BODY_HAZARDS.contains(head) || FLOOR_HAZARDS.contains(floor)) {
            return false;
        }
        if (!probe.passable(x, y, z) || !probe.passable(x, y + 1, z) || head == Material.WATER) {
            return false;
        }
        boolean swimming = feet == Material.WATER && floor == Material.WATER;
        return swimming || !probe.passable(x, y - 1, z);
    }
}
