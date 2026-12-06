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
package dev.zellys.nexus.tab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.zellys.nexus.config.NexusConfig;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;

class NametagColorTest {
    @Test
    void nothingIsColouredUnlessTheOwnerChoseAColour() {
        NexusConfig.TabSettings defaults = new NexusConfig.TabSettings(100L, BossBar.Color.BLUE, BossBar.Overlay.PROGRESS);
        assertEquals("", defaults.nametagColorAdmin());
        assertEquals("", defaults.nametagColorDefault());
        assertNull(TabService.nametagColor(defaults.nametagColorAdmin()));
        assertNull(TabService.nametagColor(null));
        assertNull(TabService.nametagColor("  "));
    }

    @Test
    void aMinecraftColourNameIsAccepted() {
        assertEquals(NamedTextColor.RED, TabService.nametagColor("red"));
        assertEquals(NamedTextColor.GOLD, TabService.nametagColor(" Gold "));
        assertNull(TabService.nametagColor("not-a-colour"));
    }
}
