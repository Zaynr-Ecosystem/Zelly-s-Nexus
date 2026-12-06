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
package dev.zellys.nexus.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Rule 24: options that ship ON are tested ON, loaded from the shipped files and not from test values. */
class ShippedDefaultsTest {
    private static NexusConfig loadShipped(Path dataFolder, String... modules) throws IOException {
        for (String module : modules) {
            Path dir = Files.createDirectories(ModuleLayout.moduleDir(dataFolder, module));
            try (InputStream in = ShippedDefaultsTest.class.getResourceAsStream("/modules/" + module + "/config.yml")) {
                assertNotNull(in, "shipped modules/" + module + "/config.yml");
                Files.copy(in, dir.resolve("config.yml"));
            }
        }
        return NexusConfig.load(dataFolder.toFile(), new YamlConfiguration());
    }

    @Test
    void shippedAuthConfigKeepsDirectVerificationOn(@TempDir Path dataFolder) throws IOException {
        NexusConfig config = loadShipped(dataFolder, "auth");

        assertTrue(config.auth().premium().directVerification(),
                "premium.direct-verification ships ON: the AUTH-J1 path must run in the default test setup");
    }

    @Test
    void shippedToolkitConfigOpensBackToEveryone(@TempDir Path dataFolder) throws IOException {
        NexusConfig config = loadShipped(dataFolder, "toolkit");

        assertTrue(config.toolkit().backOpenToAll(), "PT-42: /zn back ships open to all players");
    }

    @Test
    void backCanBeRestrictedByConfig(@TempDir Path dataFolder) throws IOException {
        YamlConfiguration root = new YamlConfiguration();
        root.set("toolkit.back.open-to-all", false);

        assertFalse(NexusConfig.load(dataFolder.toFile(), root).toolkit().backOpenToAll());
    }

    @Test
    void shippedToolkitConfigChecksSafeLandingByDefault(@TempDir Path dataFolder) throws IOException {
        NexusConfig config = loadShipped(dataFolder, "toolkit");

        assertTrue(config.toolkit().safeLanding(), "teleport.safe-landing ships ON");
        assertEquals(3, config.toolkit().safeLandingRadius());
    }

    @Test
    void safeLandingRadiusIsCapped(@TempDir Path dataFolder) {
        YamlConfiguration root = new YamlConfiguration();
        root.set("toolkit.teleport.safe-landing-radius", 500);

        assertEquals(NexusConfig.ToolkitSettings.MAX_SAFE_LANDING_RADIUS, NexusConfig.load(dataFolder.toFile(), root).toolkit().safeLandingRadius());
    }
}
