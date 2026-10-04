/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ConfigMigratorTest {

    @Test
    void versionOneConfigGainsEveryNewSectionAndKeepsItsValues() throws Exception {
        YamlConfiguration old = new YamlConfiguration();
        old.loadFromString("language: es\ndialogs: false\n");
        old.setDefaults(bundled());

        ConfigMigrator.upgrade(old);

        YamlConfiguration saved = new YamlConfiguration();
        saved.loadFromString(old.saveToString());
        assertEquals(2, saved.getInt("config-version"));
        assertEquals("es", saved.getString("language"));
        assertFalse(saved.getBoolean("dialogs"));
        assertTrue(saved.getBoolean("commands.register-root-aliases"));
        assertTrue(saved.getStringList("commands.disabled-root-aliases").contains("kill"));
        assertTrue(saved.getBoolean("updater.check-on-boot"));

        NexusConfig config = NexusConfig.load(saved);
        assertEquals(2, config.configVersion());
        assertTrue(config.isModuleEnabled("auth"));
        assertFalse(config.isModuleEnabled("debug"));
    }

    @Test
    void explicitOldVersionIsRaised() throws Exception {
        YamlConfiguration old = new YamlConfiguration();
        old.loadFromString("config-version: 1\nlanguage: en\n");
        old.setDefaults(bundled());

        ConfigMigrator.upgrade(old);

        assertEquals(2, old.getInt("config-version"));
    }

    private static YamlConfiguration bundled() throws IOException, InvalidConfigurationException {
        try (Reader reader = new InputStreamReader(Objects.requireNonNull(ConfigMigratorTest.class.getResourceAsStream("/config.yml")), StandardCharsets.UTF_8)) {
            YamlConfiguration defaults = new YamlConfiguration();
            defaults.load(reader);
            return defaults;
        }
    }
}
