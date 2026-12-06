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
package dev.zellys.nexus.kits;

/**
 * What a kit may carry. By default enchantments stay at the vanilla maximum level and only go on items they
 * are valid for; the two switches in {@code modules/items/kits/config.yml} lift those limits.
 */
public record EnchantRules(boolean allowOverMaxLevel, boolean allowAnyItem) {
    /** Highest level the game stores for an enchantment, whatever the config allows. */
    public static final int HARD_LEVEL_LIMIT = 255;

    /** The level to apply, or 0 when the enchantment may not go on this item. */
    public int resolve(int requested, int vanillaMax, boolean validForItem) {
        if (requested < 1 || (!validForItem && !allowAnyItem)) {
            return 0;
        }
        int ceiling = allowOverMaxLevel ? HARD_LEVEL_LIMIT : Math.max(1, vanillaMax);
        return Math.min(requested, ceiling);
    }
}
