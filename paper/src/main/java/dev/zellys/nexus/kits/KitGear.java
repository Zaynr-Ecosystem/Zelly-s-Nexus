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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Which materials the builder offers for armour and tools; names only, so no server is needed. */
public final class KitGear {
    public static final List<String> ARMOUR_TIERS = List.of("LEATHER", "CHAINMAIL", "IRON", "GOLDEN", "DIAMOND", "NETHERITE");
    public static final List<String> TOOL_TIERS = List.of("WOODEN", "STONE", "IRON", "GOLDEN", "DIAMOND", "NETHERITE");
    public static final List<String> ARMOUR_PIECES = List.of("HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS");
    public static final List<String> TOOLS = List.of("PICKAXE", "AXE", "SHOVEL");
    public static final List<String> FOODS = List.of("COOKED_BEEF", "COOKED_PORKCHOP", "BREAD", "GOLDEN_APPLE", "GOLDEN_CARROT");

    private KitGear() {
    }

    public static boolean isArmour(String material) {
        String name = material.toUpperCase(Locale.ROOT);
        return ARMOUR_PIECES.stream().anyMatch(piece -> name.endsWith("_" + piece));
    }

    public static List<String> armourSet(String tier) {
        List<String> out = new ArrayList<>();
        for (String piece : ARMOUR_PIECES) {
            out.add(tier.toUpperCase(Locale.ROOT) + "_" + piece);
        }
        return out;
    }

    public static List<String> toolSet(String tier) {
        List<String> out = new ArrayList<>();
        for (String tool : TOOLS) {
            out.add(tier.toUpperCase(Locale.ROOT) + "_" + tool);
        }
        return out;
    }

    public static String sword(String tier) {
        return tier.toUpperCase(Locale.ROOT) + "_SWORD";
    }

    /** Parses "#RRGGBB" or "RRGGBB" into an RGB value, or -1 when it is not a colour. */
    public static int parseRgb(String text) {
        String hex = text == null ? "" : text.trim().replace("#", "");
        if (!hex.matches("[0-9a-fA-F]{6}")) {
            return -1;
        }
        return Integer.parseInt(hex, 16);
    }
}
