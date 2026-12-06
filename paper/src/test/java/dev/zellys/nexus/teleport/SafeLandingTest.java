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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/** A saved place is only used when someone can stand there; a /back after a lava death never lands in lava again. */
class SafeLandingTest {
    private static final int FLOOR = 63;

    /** A flat stone world with the floor at y=63; blocks can be replaced per test. */
    private static final class World implements SafeLanding.Probe {
        private final Map<String, Material> blocks = new HashMap<>();

        World set(int x, int y, int z, Material type) {
            blocks.put(x + "," + y + "," + z, type);
            return this;
        }

        @Override
        public Material type(int x, int y, int z) {
            Material set = blocks.get(x + "," + y + "," + z);
            return set != null ? set : y <= FLOOR ? Material.STONE : Material.AIR;
        }

        @Override
        public boolean passable(int x, int y, int z) {
            Material type = type(x, y, z);
            return type == Material.AIR || type == Material.WATER || type == Material.LAVA || type == Material.FIRE;
        }

        @Override
        public int minY() {
            return -64;
        }

        @Override
        public int maxY() {
            return 320;
        }
    }

    @Test
    void openGroundIsSafe() {
        assertTrue(SafeLanding.isSafe(new World(), 0, FLOOR + 1, 0));
    }

    @Test
    void lavaAtTheFeetIsNotSafe() {
        assertFalse(SafeLanding.isSafe(new World().set(0, FLOOR + 1, 0, Material.LAVA), 0, FLOOR + 1, 0));
    }

    @Test
    void lavaFloorAndMagmaFloorAreNotSafe() {
        assertFalse(SafeLanding.isSafe(new World().set(0, FLOOR, 0, Material.LAVA), 0, FLOOR + 1, 0));
        assertFalse(SafeLanding.isSafe(new World().set(0, FLOOR, 0, Material.MAGMA_BLOCK), 0, FLOOR + 1, 0));
    }

    @Test
    void solidRockAtTheHeadIsNotSafe() {
        assertFalse(SafeLanding.isSafe(new World().set(0, FLOOR + 2, 0, Material.STONE), 0, FLOOR + 1, 0));
    }

    @Test
    void airFloorMeansFallingAndIsNotSafe() {
        assertFalse(SafeLanding.isSafe(new World().set(0, FLOOR, 0, Material.AIR), 0, FLOOR + 1, 0));
    }

    @Test
    void voidBelowTheWorldIsNotSafe() {
        assertFalse(SafeLanding.isSafe(new World(), 0, -64, 0));
    }

    @Test
    void headUnderwaterIsNotSafeButWadingIs() {
        assertFalse(SafeLanding.isSafe(new World().set(0, FLOOR + 1, 0, Material.WATER).set(0, FLOOR + 2, 0, Material.WATER), 0, FLOOR + 1, 0));
        assertTrue(SafeLanding.isSafe(new World().set(0, FLOOR + 1, 0, Material.WATER), 0, FLOOR + 1, 0));
    }

    @Test
    void theClosestSafeSpotIsUsedWhenTheExactOneIsLava() {
        World world = new World().set(0, FLOOR + 1, 0, Material.LAVA);
        Optional<int[]> spot = SafeLanding.search(world, 0, FLOOR + 1, 0, 3);
        assertTrue(spot.isPresent());
        assertTrue(Math.abs(spot.get()[0]) + Math.abs(spot.get()[2]) >= 1, "moved off the lava block");
    }

    @Test
    void anExactSafeSpotIsKept() {
        assertArrayEquals(new int[] {5, FLOOR + 1, 5}, SafeLanding.search(new World(), 5, FLOOR + 1, 5, 3).orElseThrow());
    }

    @Test
    void noSafeSpotWithinTheRadiusIsReportedAsEmpty() {
        World lavaLake = new World();
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                lavaLake.set(x, FLOOR, z, Material.LAVA);
            }
        }
        assertFalse(SafeLanding.search(lavaLake, 0, FLOOR + 1, 0, 2).isPresent());
    }

    @Test
    void radiusZeroChecksOnlyTheExactSpot() {
        World world = new World().set(0, FLOOR + 1, 0, Material.LAVA);
        assertFalse(SafeLanding.search(world, 0, FLOOR + 1, 0, 0).isPresent());
    }
}
