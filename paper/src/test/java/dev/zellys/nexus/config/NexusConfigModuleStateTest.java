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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NexusConfigModuleStateTest {

    @TempDir
    Path temp;

    @Test
    void rootEnabledWinsOverNestedSettings() throws IOException {
        Path moduleDir = Files.createDirectories(temp.resolve("modules/travel/toolkit"));
        Files.writeString(moduleDir.resolve("config.yml"), "enabled: true\ntoolkit:\n  rtp-min: -1000\n");
        assertTrue(NexusConfig.moduleEnabled(temp.toFile(), null, "toolkit"));
    }

    @Test
    void nestedEnabledSupportsLegacyLayout() throws IOException {
        Path moduleDir = Files.createDirectories(temp.resolve("modules/travel/toolkit"));
        Files.writeString(moduleDir.resolve("config.yml"), "toolkit:\n  enabled: true\n  rtp-min: -1000\n");
        assertTrue(NexusConfig.moduleEnabled(temp.toFile(), null, "toolkit"));
    }

    @Test
    void rootDisabledStaysDisabled() throws IOException {
        Path moduleDir = Files.createDirectories(temp.resolve("modules/travel/toolkit"));
        Files.writeString(moduleDir.resolve("config.yml"), "enabled: false\ntoolkit:\n  rtp-min: -1000\n");
        assertFalse(NexusConfig.moduleEnabled(temp.toFile(), null, "toolkit"));
    }

    @Test
    void rootConfigFallbackIsUsedWithoutModuleFile() {
        YamlConfiguration root = new YamlConfiguration();
        root.set("modules.toolkit.enabled", true);
        assertTrue(NexusConfig.moduleEnabled(temp.toFile(), root, "toolkit"));
    }
}
