/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.common.world;

public record WorldProfile(
        String worldName,
        String alias,
        String chatProfile,
        String tabProfile,
        String deathProfile,
        boolean pvp,
        boolean allowPranks,
        boolean keepInventory
) {
    public static WorldProfile defaultProfile(String worldName) {
        return new WorldProfile(
                worldName != null ? worldName : "world",
                worldName != null ? worldName : "world",
                "default",
                "default",
                "default",
                true,
                true,
                false
        );
    }
}
