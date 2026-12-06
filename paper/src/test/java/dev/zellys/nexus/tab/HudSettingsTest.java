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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import net.kyori.adventure.bossbar.BossBar;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HudSettingsTest {
    @TempDir
    Path dir;

    @Test
    void perWorldOverridesInheritTheDefaults() throws Exception {
        Path cfg = dir.resolve("config.yml");
        Files.writeString(cfg, String.join("\n",
            "scoreboard:",
            "  enabled: true",
            "  title: Main",
            "  lines: [a, b]",
            "  worlds:",
            "    World_Nether:",
            "      lines: [hot]",
            "    lobby:",
            "      enabled: false",
            "bossbar:",
            "  persistent:",
            "    enabled: true",
            "    text: hi",
            "    color: red",
            "    progress: 4",
            "    worlds:",
            "      world_the_end: {enabled: false}",
            ""));
        HudService.Settings s = HudService.Settings.load(cfg.toFile());
        assertEquals("Main", s.sidebarFor("world_nether").title());
        assertEquals(java.util.List.of("hot"), s.sidebarFor("world_nether").lines());
        assertFalse(s.sidebarFor("lobby").enabled());
        assertTrue(s.sidebarFor("unknown").enabled());
        assertEquals(BossBar.Color.RED, s.barFor("world").color());
        assertEquals(1f, s.barFor("world").progress());
        assertFalse(s.barFor("world_the_end").enabled());
        assertFalse(HudService.Settings.load(null).sidebar().enabled());
    }

    @Test
    void teamNamesSortHigherWeightsFirstAndFitSixteenChars() {
        String admin = TabService.sortedTeamName(100, "Zed");
        String member = TabService.sortedTeamName(1, "Abe");
        assertTrue(admin.compareTo(member) < 0);
        assertEquals("zn999LongPlayerN", TabService.sortedTeamName(0, "LongPlayerName_x"));
        assertEquals("zn000Top", TabService.sortedTeamName(5000, "Top"));
    }
}
