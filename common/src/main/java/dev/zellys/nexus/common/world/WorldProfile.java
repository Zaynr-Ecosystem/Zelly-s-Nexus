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
