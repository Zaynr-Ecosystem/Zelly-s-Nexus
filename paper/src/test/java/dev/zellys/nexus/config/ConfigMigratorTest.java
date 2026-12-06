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
        assertEquals(3, saved.getInt("config-version"));
        assertEquals("es", saved.getString("language"));
        assertFalse(saved.contains("use_dialogs", true));
        assertFalse(saved.contains("dialogs", true));
        assertFalse(saved.contains("gui-mode", true));
        assertTrue(saved.getBoolean("bedrock_forms"));
        assertTrue(saved.getBoolean("setup_notice"));
        assertFalse(saved.getBoolean("apply_recommended_on_start"));
        assertFalse(saved.getBoolean("admin_tiers.enabled"));
        assertFalse(saved.contains("commands", true));
        assertTrue(saved.getBoolean("updater.check-on-boot"));

        NexusConfig config = NexusConfig.load(saved);
        assertEquals(3, config.configVersion());
        assertFalse(config.isModuleEnabled("auth"));
        assertFalse(config.isModuleEnabled("debug"));
    }

    @Test
    void legacyDialogAndRootAliasKeysAreRemoved() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("dialogs: true\ngui-mode: auto\nuse_dialogs: false\ncommands:\n  register-root-aliases: true\n  disabled-root-aliases: [kill]\n");
        config.setDefaults(bundled());

        ConfigMigrator.upgrade(config);

        assertFalse(config.contains("use_dialogs", true));
        assertFalse(config.contains("dialogs", true));
        assertFalse(config.contains("gui-mode", true));
        assertFalse(config.contains("commands", true));
    }

    @Test
    void explicitOldVersionIsRaised() throws Exception {
        YamlConfiguration old = new YamlConfiguration();
        old.loadFromString("config-version: 1\nlanguage: en\n");
        old.setDefaults(bundled());

        ConfigMigrator.upgrade(old);

        assertEquals(3, old.getInt("config-version"));
    }

    @Test
    void legacyRemovedKeysLogSingleSummaryLineAndLoadCleanly() throws Exception {
        YamlConfiguration old = new YamlConfiguration();
        old.loadFromString("""
                config-version: 2
                language: es
                use_dialogs: false
                dialogs: false
                gui-mode: inventory
                prank-inventory: true
                commands:
                  register-root-aliases: true
                  disabled-root-aliases: [tpa, home]
                """);
        old.setDefaults(bundled());

        java.util.List<String> warnings = new java.util.ArrayList<>();
        ConfigMigrator.upgrade(old, warnings::add);

        assertEquals(1, warnings.size(), "Expected exactly one summary warning line for removed legacy keys");
        String summary = warnings.get(0);
        assertTrue(summary.contains("commands.register-root-aliases"), summary);
        assertTrue(summary.contains("commands.disabled-root-aliases"), summary);
        assertTrue(summary.contains("dialogs"), summary);
        assertTrue(summary.contains("gui-mode"), summary);
        assertTrue(summary.contains("prank-inventory"), summary);

        YamlConfiguration reloaded = new YamlConfiguration();
        reloaded.loadFromString(old.saveToString());
        assertFalse(reloaded.contains("commands", true));
        assertFalse(reloaded.contains("dialogs", true));
        assertFalse(reloaded.contains("gui-mode", true));
        assertFalse(reloaded.contains("prank-inventory", true));
        assertFalse(reloaded.contains("use_dialogs", true));

        NexusConfig loaded = NexusConfig.load(reloaded);
        assertEquals(3, loaded.configVersion());
        assertTrue(loaded.dialogs());
        assertTrue(loaded.useDialogs());
    }

    @Test
    void cleanConfigLogsNoLegacyKeyWarningAndHandlesNonBooleanUseDialogs() throws Exception {
        YamlConfiguration clean = new YamlConfiguration();
        clean.loadFromString("config-version: 3\nlanguage: en\nuse_dialogs: legacy\n");
        clean.setDefaults(bundled());

        java.util.List<String> warnings = new java.util.ArrayList<>();
        ConfigMigrator.upgrade(clean, warnings::add);

        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.getFirst().contains("use_dialogs"), warnings.toString());
        NexusConfig loaded = NexusConfig.load(clean);
        assertTrue(loaded.dialogs());
        assertTrue(loaded.useDialogs());
    }

    private static YamlConfiguration bundled() throws IOException, InvalidConfigurationException {
        try (Reader reader = new InputStreamReader(Objects.requireNonNull(ConfigMigratorTest.class.getResourceAsStream("/config.yml")), StandardCharsets.UTF_8)) {
            YamlConfiguration defaults = new YamlConfiguration();
            defaults.load(reader);
            return defaults;
        }
    }
}
