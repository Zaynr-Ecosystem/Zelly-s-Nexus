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
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

class ItemEditLoreTest {

    @Test
    void addStopsAtTheConfiguredLineCount() {
        List<Component> lore = ItemEditSubcommand.placeLore(null, 0, Component.text("a"), 2);
        lore = ItemEditSubcommand.placeLore(lore, lore.size(), Component.text("b"), 2);
        assertEquals(List.of(Component.text("a"), Component.text("b")), lore);
        assertNull(ItemEditSubcommand.placeLore(lore, lore.size(), Component.text("c"), 2));
    }

    @Test
    void setRejectsLinesOutsideTheLimitAndPadsGaps() {
        assertNull(ItemEditSubcommand.placeLore(List.of(), 8, Component.text("x"), 8));
        assertNull(ItemEditSubcommand.placeLore(List.of(), -1, Component.text("x"), 8));
        List<Component> lore = ItemEditSubcommand.placeLore(List.of(), 2, Component.text("x"), 8);
        assertEquals(List.of(Component.empty(), Component.empty(), Component.text("x")), lore);
    }
}
