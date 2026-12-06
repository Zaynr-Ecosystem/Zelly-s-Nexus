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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The presets offered when a kit is created. "inventory" (the admin's own items) is handled by the command. */
public final class KitPresets {
    public static final String OWN_INVENTORY = "inventory";
    private static final Map<String, KitPreset> ALL = new LinkedHashMap<>();

    static {
        add("iron_starter",
                piece("IRON_SWORD", 1), piece("IRON_PICKAXE", 1), piece("IRON_AXE", 1),
                piece("IRON_HELMET", 1), piece("IRON_CHESTPLATE", 1), piece("IRON_LEGGINGS", 1), piece("IRON_BOOTS", 1),
                piece("COOKED_BEEF", 32));
        add("diamond_pvp",
                piece("DIAMOND_SWORD", 1, "sharpness", 3, "unbreaking", 3),
                piece("DIAMOND_HELMET", 1, "protection", 3, "unbreaking", 3),
                piece("DIAMOND_CHESTPLATE", 1, "protection", 3, "unbreaking", 3),
                piece("DIAMOND_LEGGINGS", 1, "protection", 3, "unbreaking", 3),
                piece("DIAMOND_BOOTS", 1, "protection", 3, "unbreaking", 3),
                piece("GOLDEN_APPLE", 8), piece("TOTEM_OF_UNDYING", 1));
        add("netherite_max",
                piece("NETHERITE_SWORD", 1, "sharpness", 5, "unbreaking", 3, "mending", 1),
                piece("NETHERITE_HELMET", 1, "protection", 4, "unbreaking", 3, "mending", 1),
                piece("NETHERITE_CHESTPLATE", 1, "protection", 4, "unbreaking", 3, "mending", 1),
                piece("NETHERITE_LEGGINGS", 1, "protection", 4, "unbreaking", 3, "mending", 1),
                piece("NETHERITE_BOOTS", 1, "protection", 4, "unbreaking", 3, "mending", 1),
                piece("GOLDEN_APPLE", 16), piece("TOTEM_OF_UNDYING", 1));
        add("archer",
                piece("BOW", 1, "power", 4, "unbreaking", 3), piece("ARROW", 64),
                piece("LEATHER_HELMET", 1), piece("LEATHER_CHESTPLATE", 1),
                piece("LEATHER_LEGGINGS", 1), piece("LEATHER_BOOTS", 1), piece("COOKED_BEEF", 16));
        add("miner",
                piece("DIAMOND_PICKAXE", 1, "efficiency", 4, "unbreaking", 3),
                piece("DIAMOND_SHOVEL", 1, "efficiency", 3), piece("DIAMOND_AXE", 1, "efficiency", 3),
                piece("TORCH", 64), piece("COOKED_BEEF", 32));
    }

    private KitPresets() {
    }

    public static List<String> ids() {
        return List.copyOf(ALL.keySet());
    }

    public static Optional<KitPreset> find(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(ALL.get(id.toLowerCase(java.util.Locale.ROOT)));
    }

    private static KitPreset.Piece piece(String material, int amount, Object... enchantments) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < enchantments.length; i += 2) {
            map.put((String) enchantments[i], (Integer) enchantments[i + 1]);
        }
        return new KitPreset.Piece(material, amount, map);
    }

    private static void add(String id, KitPreset.Piece... pieces) {
        ALL.put(id, new KitPreset(id, List.of(pieces)));
    }
}
