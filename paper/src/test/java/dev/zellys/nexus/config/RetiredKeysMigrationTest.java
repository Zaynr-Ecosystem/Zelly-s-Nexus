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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RetiredKeysMigrationTest {

    @TempDir
    Path dir;

    private Path write(String relative, String text) throws Exception {
        Path file = dir.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
        return file;
    }

    private long backups(String prefix) throws Exception {
        Path folder = dir.resolve("backups");
        if (!Files.exists(folder)) {
            return 0;
        }
        try (var files = Files.list(folder)) {
            return files.filter(f -> f.getFileName().toString().startsWith(prefix)).count();
        }
    }

    @Test
    void retiredAuthSettingsAreRemovedOnceWithABackup() throws Exception {
        Path auth = write("modules/accounts/auth/config.yml", """
                min-password-length: 10
                otp-expiry-seconds: 300
                email:
                  ask-players: true
                """);
        List<String> log = new ArrayList<>();

        ConfigMigrator.removeRetired(dir, log::add, log::add);
        ConfigMigrator.removeRetired(dir, log::add, log::add);

        YamlConfiguration saved = YamlConfiguration.loadConfiguration(auth.toFile());
        assertEquals(10, saved.getInt("min-password-length"));
        assertFalse(saved.contains("otp-expiry-seconds"));
        assertFalse(saved.contains("email"));
        assertEquals(1, backups("auth-config"));
        assertEquals(1, log.size());
    }

    @Test
    void retiredClanDataIsRemovedWithABackupAndTheRestSurvives() throws Exception {
        Path clans = write("data/community/clans/clans.yml", """
                clans:
                  Alpha:
                    owner: 00000000-0000-0000-0000-000000000001
                    banner: red
                    locale: es
                    warsWon: 3
                    wars: [Beta]
                    trusted: []
                    muted: [00000000-0000-0000-0000-000000000002]
                """);

        ConfigMigrator.removeRetired(dir, s -> {}, s -> {});

        String saved = Files.readString(clans);
        for (String gone : new String[] {"banner", "locale", "warsWon", "wars:", "trusted"}) {
            assertFalse(saved.contains(gone), gone);
        }
        assertTrue(saved.contains("muted"));
        assertTrue(saved.contains("Alpha"));
        assertEquals(1, backups("clans-data"));
    }

    @Test
    void anOlderAuthConfigGetsTheRecoveryOptionsOnceWithABackup() throws Exception {
        Path auth = write("modules/accounts/auth/config.yml", "min-password-length: 10\nrecovery:\n  code-length: 20\n");
        List<String> log = new ArrayList<>();

        ConfigMigrator.addRecoveryKeys(dir, log::add, log::add);
        ConfigMigrator.addRecoveryKeys(dir, log::add, log::add);

        YamlConfiguration saved = YamlConfiguration.loadConfiguration(auth.toFile());
        assertEquals(10, saved.getInt("min-password-length"));
        assertEquals(20, saved.getInt("recovery.code-length"), "a value the admin chose stays");
        assertEquals(15, saved.getInt("recovery.admin-code-minutes"));
        assertTrue(saved.getBoolean("recovery.offer-after-register"));
        assertTrue(saved.getBoolean("recovery.clear-second-factor"));
        assertEquals(4, saved.getInt("pin.min-length"));
        assertEquals(8, saved.getInt("pin.max-length"));
        assertEquals(1, backups("auth-config"));
        assertEquals(1, log.size());
    }

    @Test
    void aCurrentAuthConfigOrNoConfigGetsNoRecoveryBackup() throws Exception {
        ConfigMigrator.addRecoveryKeys(dir, s -> {}, s -> {});
        assertEquals(0, backups(""));
        StringBuilder yaml = new StringBuilder();
        dev.zellys.nexus.auth.RecoverySettings.DEFAULTS.forEach((key, value) -> yaml.append(key).append(": ").append(value).append('\n'));
        write("modules/accounts/auth/config.yml", yaml.toString());
        ConfigMigrator.addRecoveryKeys(dir, s -> {}, s -> {});
        assertEquals(0, backups(""));
    }

    @Test
    void aCleanInstallGetsNoBackup() throws Exception {
        write("modules/accounts/auth/config.yml", "min-password-length: 8\n");

        ConfigMigrator.removeRetired(dir, s -> {}, s -> {});

        assertEquals(0, backups(""));
    }

    @Test
    void shippedAuthConfigHasNoRetiredKeys() throws Exception {
        try (var in = getClass().getClassLoader().getResourceAsStream("modules/auth/config.yml")) {
            String yaml = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            assertFalse(yaml.contains("otp-expiry-seconds"));
            assertFalse(yaml.contains("ask-players"));
        }
    }
}
