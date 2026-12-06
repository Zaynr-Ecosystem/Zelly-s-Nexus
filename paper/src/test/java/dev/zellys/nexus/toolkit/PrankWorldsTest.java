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
package dev.zellys.nexus.toolkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.toolkit.commands.player.PrankWorlds;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class PrankWorldsTest {
    private static NexusConfig.ToolkitSettings settings(List<String> worlds) {
        YamlConfiguration yaml = new YamlConfiguration();
        if (worlds != null) {
            yaml.set("toolkit.pranks.worlds", worlds);
        }
        return NexusConfig.load(yaml).toolkit();
    }

    @Test
    void everyWorldIsAllowedUnlessAListSaysOtherwise() {
        assertTrue(settings(null).prankAllowedIn("world_nether"));
        assertTrue(settings(List.of("*")).prankAllowedIn("anything"));
        assertTrue(settings(List.of("Lobby")).prankAllowedIn("lobby"));
        assertFalse(settings(List.of("lobby")).prankAllowedIn("world"));
        assertFalse(settings(List.of()).prankAllowedIn("world"));
    }

    @Test
    void toggleExpandsTheWildcardAndFlipsOneWorld() {
        List<String> loaded = List.of("world", "lobby");
        assertEquals(List.of("world"), PrankWorlds.toggle(List.of("*"), loaded, "lobby"));
        assertEquals(List.of("world", "lobby"), PrankWorlds.toggle(List.of("world"), loaded, "lobby"));
        assertEquals(List.of(), PrankWorlds.toggle(List.of("world"), loaded, "WORLD"));
    }
}
