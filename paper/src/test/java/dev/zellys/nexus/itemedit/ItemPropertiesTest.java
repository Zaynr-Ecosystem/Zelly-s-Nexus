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
package dev.zellys.nexus.itemedit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Color;
import org.bukkit.inventory.ItemRarity;
import org.junit.jupiter.api.Test;

class ItemPropertiesTest {
    @Test
    void boundedRejectsOutOfRangeAndText() {
        assertEquals(64, ItemProperties.bounded("64", 1, 99));
        assertEquals(1, ItemProperties.bounded(" 1 ", 1, 99));
        assertNull(ItemProperties.bounded("0", 1, 99));
        assertNull(ItemProperties.bounded("100", 1, 99));
        assertNull(ItemProperties.bounded("ten", 1, 99));
    }

    @Test
    void colorAcceptsHexAndRgbOnly() {
        assertEquals(Color.fromRGB(0xFF5555), ItemProperties.color("#FF5555"));
        assertEquals(Color.fromRGB(255, 85, 85), ItemProperties.color("255,85,85"));
        assertNull(ItemProperties.color("#GG0000"));
        assertNull(ItemProperties.color("256,0,0"));
        assertNull(ItemProperties.color("red"));
    }

    @Test
    void booleansAndRaritiesParseCaseInsensitively() {
        assertTrue(ItemProperties.bool("ON"));
        assertFalse(ItemProperties.bool("false"));
        assertNull(ItemProperties.bool("maybe"));
        assertEquals(ItemRarity.EPIC, ItemProperties.rarity("Epic"));
        assertNull(ItemProperties.rarity("legendary"));
    }

    @Test
    void everyPropertyExceptFreeTextOffersSuggestions() {
        for (String name : ItemProperties.NAMES) {
            if (!name.equals("itemmodel") && !name.equals("skullowner")) {
                assertFalse(ItemProperties.suggestions(name).isEmpty(), name);
            }
        }
        assertTrue(ItemProperties.suggestions("glow").contains(ItemProperties.RESET));
    }
}
