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

import dev.zellys.nexus.ban.BanAudit;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScreensMigrationTest {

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
    void oldKeysMoveToTheRootSectionOnceWithABackup() throws Exception {
        Path ban = write("modules/accounts/ban/config.yml", """
                server-name: Nexus
                screens: false
                date-format: dd/MM/yyyy
                help-url: https://zz.test/help
                appeal-url: https://zz.test/appeal
                store-url: ''
                """);
        Path control = write("modules/admin/servercontrol/config.yml", "kick-message: '<red>Back soon'\n");
        YamlConfiguration root = new YamlConfiguration();
        List<String> log = new ArrayList<>();

        assertTrue(ConfigMigrator.migrateScreens(dir, root, log::add, log::add));

        assertFalse(root.getBoolean("screens.enabled", true));
        assertEquals("dd/MM/yyyy", root.getString("screens.date-format"));
        assertEquals("https://zz.test/help", root.getString("screens.links.help-url"));
        assertEquals("https://zz.test/appeal", root.getString("screens.links.appeal-url"));
        assertEquals("<red>Back soon", root.getString("screens.templates.stop"));
        assertEquals("<red>Back soon", root.getString("screens.templates.restart"));
        YamlConfiguration moved = YamlConfiguration.loadConfiguration(ban.toFile());
        assertEquals("Nexus", moved.getString("server-name"));
        assertFalse(moved.contains("help-url"));
        assertFalse(YamlConfiguration.loadConfiguration(control.toFile()).contains("kick-message"));
        assertEquals(1, backups("ban-config"));
        assertEquals(1, backups("servercontrol-config"));
        assertFalse(ConfigMigrator.migrateScreens(dir, root, log::add, log::add));
    }

    @Test
    void theShippedKickMessageBecomesTheNewDefaultScreen() throws Exception {
        write("modules/admin/servercontrol/config.yml",
                "kick-message: '<red>Server is stopping or restarting.<newline><gray>Please rejoin shortly.'\n");
        YamlConfiguration root = new YamlConfiguration();

        assertTrue(ConfigMigrator.migrateScreens(dir, root, s -> {}, s -> {}));

        assertFalse(root.contains("screens.templates.stop"));
    }

    @Test
    void olderBanRecordsGetAnIdAfterABackup() throws Exception {
        write("modules/accounts/ban/ban-audit.yml", """
                records:
                - {kind: ban, target: Bob, reason: x, staff: Zar, created-at: 1}
                - {kind: unban, target: Eve, reason: '', staff: Zar, created-at: 2}
                """);
        Path audit = ModulePaths.resolveDataFile(dir, "ban", "ban-audit.yml");

        ConfigMigrator.backfillBanIds(dir, s -> {}, s -> {});
        ConfigMigrator.backfillBanIds(dir, s -> {}, s -> {});

        BanAudit reloaded = new BanAudit(audit);
        assertEquals(6, reloaded.banId("bob").length());
        assertEquals("", reloaded.banId("Eve"));
        assertEquals(1, backups("ban-audit"));
        String id = reloaded.record("tempban", "Bob", "y", "Zar", new Date(), new Date());
        assertEquals(id, reloaded.banId("Bob"));
    }

    @Test
    void oldPrefixBecomesUppercaseOnceWithABackup() throws Exception {
        Path config = write("config.yml", "theme:\n  prefix: '<red>[Zn]</red>'\n");
        List<String> log = new ArrayList<>();

        assertTrue(ConfigMigrator.uppercasePrefix(dir, log::add, log::add));
        assertFalse(ConfigMigrator.uppercasePrefix(dir, log::add, log::add));

        assertEquals("<red>[ZN]</red>", YamlConfiguration.loadConfiguration(config.toFile()).getString("theme.prefix"));
        assertEquals(1, backups("config-"));
    }
}
