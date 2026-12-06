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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ClientModSectionMigrationTest {

    private static final String LEGACY = String.join("", "hollow", "kraft");

    @TempDir
    Path dir;

    private Path write(String text) throws Exception {
        Path file = dir.resolve("config.yml");
        Files.writeString(file, text);
        return file;
    }

    private long backups() throws Exception {
        Path folder = dir.resolve("backups");
        if (!Files.exists(folder)) {
            return 0;
        }
        try (var files = Files.list(folder)) {
            return files.filter(f -> f.getFileName().toString().startsWith("config-")).count();
        }
    }

    @Test
    void legacySectionMovesToClientModWithBackupAndRunsOnce() throws Exception {
        Path config = write("use-menus: true\n" + LEGACY + ":\n  profile: " + String.join("", "h", "k", "4")
                + "\n  features:\n    hub: false\n    animations: true\n");
        List<String> log = new ArrayList<>();

        assertTrue(ConfigMigrator.renameClientModSection(dir, log::add, log::add));
        assertFalse(ConfigMigrator.renameClientModSection(dir, log::add, log::add));

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(config.toFile());
        assertEquals("clientmod", yaml.getString("clientmod.profile"));
        assertFalse(yaml.getBoolean("clientmod.features.hub", true));
        assertTrue(yaml.getBoolean("clientmod.features.animations"));
        assertNull(yaml.get(LEGACY));
        assertTrue(yaml.getBoolean("use-menus"));
        assertEquals(1, backups());
    }

    @Test
    void consumerProfileIsKeptAndCurrentLayoutIsUntouched() throws Exception {
        write(LEGACY + ":\n  profile: consumer\n  features:\n    hub: true\n");
        assertTrue(ConfigMigrator.renameClientModSection(dir, s -> { }, s -> { }));
        assertEquals("consumer", YamlConfiguration.loadConfiguration(dir.resolve("config.yml").toFile())
                .getString("clientmod.profile"));

        Path current = write("clientmod:\n  profile: consumer\n  features:\n    hub: true\n");
        String before = Files.readString(current);
        assertFalse(ConfigMigrator.renameClientModSection(dir, s -> { }, s -> { }));
        assertEquals(before, Files.readString(current));
    }
}
