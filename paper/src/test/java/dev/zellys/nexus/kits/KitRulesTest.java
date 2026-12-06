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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class KitRulesTest {
    @Test
    void vanillaLimitsApplyByDefault() {
        EnchantRules rules = KitsSettings.DEFAULTS.rules();

        assertEquals(5, rules.resolve(9, 5, true), "level is capped at the vanilla maximum");
        assertEquals(3, rules.resolve(3, 5, true));
        assertEquals(0, rules.resolve(3, 5, false), "an enchantment the item does not accept is refused");
        assertEquals(0, rules.resolve(0, 5, true));
    }

    @Test
    void overridesLiftEachLimitOnItsOwn() {
        assertEquals(10, new EnchantRules(true, false).resolve(10, 5, true));
        assertEquals(0, new EnchantRules(true, false).resolve(10, 5, false));
        assertEquals(5, new EnchantRules(false, true).resolve(9, 5, false));
        assertEquals(EnchantRules.HARD_LEVEL_LIMIT, new EnchantRules(true, true).resolve(9999, 5, false));
    }

    @Test
    void everyPresetHasItemsAndTheDocumentedIds() {
        assertEquals(java.util.List.of("iron_starter", "diamond_pvp", "netherite_max", "archer", "miner"), KitPresets.ids());
        for (String id : KitPresets.ids()) {
            assertFalse(KitPresets.find(id).orElseThrow().pieces().isEmpty(), id);
        }
        assertTrue(KitPresets.find("nope").isEmpty());
        assertTrue(KitPresets.find(null).isEmpty());
        assertTrue(KitPresets.find("DIAMOND_PVP").isPresent());
    }
}
