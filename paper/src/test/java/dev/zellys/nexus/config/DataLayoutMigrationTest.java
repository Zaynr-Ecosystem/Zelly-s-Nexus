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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DataLayoutMigrationTest {
    private static Path backupRoot(Path folder) throws IOException {
        try (Stream<Path> list = Files.list(folder.resolve("backups"))) {
            return list.filter(Files::isDirectory).findFirst().orElseThrow();
        }
    }

    @Test
    void migratesEveryLegacyLocationAfterAFullBackup(@TempDir Path folder) throws IOException {
        Files.createDirectories(folder.resolve("modules/clans"));
        Files.writeString(folder.resolve("modules/clans/clans.yml"), "clan: 1\n");
        Files.writeString(folder.resolve("homes.yml"), "home: 1\n");
        Files.createDirectories(folder.resolve("modules/inventory/snapshots"));
        Files.writeString(folder.resolve("modules/inventory/snapshots/a.yml"), "s: 1\n");
        Files.createDirectories(folder.resolve("debug"));
        Files.writeString(folder.resolve("debug/debug-1.log"), "ok\n");
        Files.writeString(folder.resolve("recommended-backup.yml"), "r: 1\n");
        List<String> warnings = new ArrayList<>();
        ModulePaths.init(warnings::add);

        ModulePaths.migrateAll(folder);

        assertEquals("clan: 1\n", Files.readString(folder.resolve("data/community/clans/clans.yml")));
        assertEquals("home: 1\n", Files.readString(folder.resolve("data/travel/toolkit/homes.yml")));
        assertEquals("s: 1\n", Files.readString(folder.resolve("data/admin/inventory/snapshots/a.yml")));
        assertEquals("ok\n", Files.readString(folder.resolve("logs/debug/debug-1.log")));
        assertEquals("r: 1\n", Files.readString(folder.resolve("backups/recommended-backup.yml")));
        assertFalse(Files.exists(folder.resolve("debug")));
        Path backup = backupRoot(folder);
        assertTrue(backup.getFileName().toString().endsWith("_pre-migration"));
        assertEquals("clan: 1\n", Files.readString(backup.resolve("modules/clans/clans.yml")));
        assertEquals("home: 1\n", Files.readString(backup.resolve("homes.yml")));
        assertEquals("s: 1\n", Files.readString(backup.resolve("modules/inventory/snapshots/a.yml")));
        assertEquals("ok\n", Files.readString(backup.resolve("debug/debug-1.log")));
    }

    @Test
    void doesNotBackUpWhenAlreadyMigrated(@TempDir Path folder) throws IOException {
        ModulePaths.init(s -> { });
        assertNull(ModulePaths.backupBeforeMigration(folder));
        assertFalse(Files.exists(folder.resolve("backups")));
    }

    @Test
    void logFilesAreDatedAndPruned(@TempDir Path folder) throws IOException {
        Path logs = Files.createDirectories(folder.resolve("logs"));
        LocalDate today = LocalDate.of(2026, 11, 22);
        Path old = Files.writeString(LogFiles.fileFor(logs, today.minusDays(20)), "x");
        Path recent = Files.writeString(LogFiles.fileFor(logs, today.minusDays(2)), "x");
        Path other = Files.writeString(logs.resolve("keep.txt"), "x");

        new LogFiles(logs, 14).prune(today);

        assertFalse(Files.exists(old));
        assertTrue(Files.exists(recent));
        assertTrue(Files.exists(other));
        assertNotNull(LogFiles.fileFor(logs, today));
    }
}
