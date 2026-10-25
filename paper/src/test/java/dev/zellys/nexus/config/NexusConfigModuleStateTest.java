/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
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
        Path moduleDir = Files.createDirectories(temp.resolve("modules/toolkit"));
        Files.writeString(moduleDir.resolve("config.yml"), "enabled: true\ntoolkit:\n  rtp-min: -1000\n");
        assertTrue(NexusConfig.moduleEnabled(temp.toFile(), null, "toolkit"));
    }

    @Test
    void nestedEnabledSupportsLegacyLayout() throws IOException {
        Path moduleDir = Files.createDirectories(temp.resolve("modules/toolkit"));
        Files.writeString(moduleDir.resolve("config.yml"), "toolkit:\n  enabled: true\n  rtp-min: -1000\n");
        assertTrue(NexusConfig.moduleEnabled(temp.toFile(), null, "toolkit"));
    }

    @Test
    void rootDisabledStaysDisabled() throws IOException {
        Path moduleDir = Files.createDirectories(temp.resolve("modules/toolkit"));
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
