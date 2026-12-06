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
import java.util.Locale;
import java.util.Map;

/** The quick enchantment sets of the kit builder, chosen by what the item is. Level {@link #MAX} means "vanilla maximum". */
public final class KitEnchantSets {
    public static final int MAX = Integer.MAX_VALUE;

    private KitEnchantSets() {
    }

    /** Enchantments for one item; {@code coreOnly} keeps just damage or protection, durability and mending (the PvP set). */
    public static Map<String, Integer> forMaterial(String material, boolean coreOnly) {
        String name = material.toUpperCase(Locale.ROOT);
        Map<String, Integer> out = new LinkedHashMap<>();
        if (name.endsWith("_SWORD")) {
            core(out, "sharpness", true);
            extra(out, coreOnly, "sweeping_edge", MAX, "looting", MAX, "fire_aspect", 2);
        } else if (name.endsWith("_HELMET")) {
            core(out, "protection", true);
            extra(out, coreOnly, "respiration", MAX, "aqua_affinity", 1);
        } else if (name.endsWith("_BOOTS")) {
            core(out, "protection", true);
            extra(out, coreOnly, "feather_falling", MAX, "depth_strider", MAX);
        } else if (name.endsWith("_CHESTPLATE") || name.endsWith("_LEGGINGS")) {
            core(out, "protection", true);
        } else if (name.endsWith("_PICKAXE") || name.endsWith("_SHOVEL") || name.endsWith("_AXE")) {
            core(out, "efficiency", true);
            extra(out, coreOnly, "fortune", MAX);
        } else if (name.equals("BOW")) {
            core(out, "power", false);
            extra(out, coreOnly, "infinity", 1, "punch", MAX);
        } else if (name.equals("CROSSBOW")) {
            core(out, "quick_charge", true);
        } else if (name.equals("TRIDENT")) {
            core(out, "impaling", true);
            extra(out, coreOnly, "loyalty", MAX);
        }
        return out;
    }

    private static void core(Map<String, Integer> out, String main, boolean mending) {
        out.put(main, MAX);
        out.put("unbreaking", MAX);
        if (mending) {
            out.put("mending", 1);
        }
    }

    private static void extra(Map<String, Integer> out, boolean coreOnly, Object... pairs) {
        if (coreOnly) {
            return;
        }
        for (int i = 0; i < pairs.length; i += 2) {
            out.put((String) pairs[i], (Integer) pairs[i + 1]);
        }
    }
}
