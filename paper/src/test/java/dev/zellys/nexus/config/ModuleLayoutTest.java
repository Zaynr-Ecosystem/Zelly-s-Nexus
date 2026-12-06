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

import dev.zellys.nexus.common.boot.ModuleGroups;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModuleLayoutTest {
    @TempDir
    Path dir;

    private void write(String relative, String text) throws IOException {
        Path file = dir.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    @Test
    void everyModuleIsInExactlyOneGroupInOneFixedOrder() {
        List<String> ordered = ModuleGroups.orderedIds();
        assertEquals(NexusConfig.MODULE_IDS, ordered);
        assertEquals(21, ordered.size());
        assertEquals(21, new HashSet<>(ordered).size());
        for (String id : ordered) {
            assertNotNull(ModuleGroups.of(id).key());
            assertFalse(ModuleGroups.of(id) == ModuleGroups.OTHER, id);
        }
        assertEquals(ModuleGroups.OTHER, ModuleGroups.of("not-a-module"));
        assertTrue(ModuleGroups.order("auth") < ModuleGroups.order("chat"));
        assertTrue(ModuleGroups.order("chat") < ModuleGroups.order("homes"));
        assertTrue(ModuleGroups.order("homes") < ModuleGroups.order("inventory"));
    }

    @Test
    void groupFoldersAreTheGroupKeys() {
        assertEquals(dir.resolve("modules/accounts/auth"), ModuleLayout.moduleDir(dir, "auth"));
        assertEquals(dir.resolve("data/community/clans"), ModuleLayout.dataDir(dir, "clans"));
        assertEquals(dir.resolve("modules/travel/homes/config.yml").toFile(), ModuleLayout.configFile(dir.toFile(), "homes"));
    }

    @Test
    void theFlatLayoutMovesIntoGroupsAfterATimestampedBackup() throws Exception {
        write("modules/auth/config.yml", "enabled: true\n");
        write("modules/motd/config.yml", "enabled: false\n");
        write("modules/motd/icons/a.png", "png");
        write("data/auth/auth.yml", "users: {}\n");
        write("data/toolkit/homes.yml", "homes: {}\n");
        List<String> info = new ArrayList<>();
        List<String> warn = new ArrayList<>();

        Path backup = ModuleLayout.migrate(dir, info::add, warn::add);

        assertNotNull(backup);
        assertTrue(backup.getFileName().toString().endsWith("_pre-module-groups"));
        assertTrue(warn.isEmpty(), warn.toString());
        assertEquals("enabled: true\n", Files.readString(dir.resolve("modules/accounts/auth/config.yml")));
        assertEquals("png", Files.readString(dir.resolve("modules/community/motd/icons/a.png")));
        assertEquals("users: {}\n", Files.readString(dir.resolve("data/accounts/auth/auth.yml")));
        assertEquals("homes: {}\n", Files.readString(dir.resolve("data/travel/toolkit/homes.yml")));
        assertFalse(Files.exists(dir.resolve("modules/auth")));
        assertFalse(Files.exists(dir.resolve("data/toolkit")));
        assertEquals("enabled: true\n", Files.readString(backup.resolve("modules/auth/config.yml")));
        assertEquals("users: {}\n", Files.readString(backup.resolve("data/auth/auth.yml")));
        assertEquals("homes: {}\n", Files.readString(backup.resolve("data/toolkit/homes.yml")));
    }

    @Test
    void runningTheMigrationTwiceChangesNothingTheSecondTime() throws Exception {
        write("modules/ban/config.yml", "enabled: true\n");
        assertNotNull(ModuleLayout.migrate(dir, s -> { }, s -> { }));
        assertNull(ModuleLayout.migrate(dir, s -> { }, s -> { }));
        assertEquals("enabled: true\n", Files.readString(dir.resolve("modules/accounts/ban/config.yml")));
        try (Stream<Path> backups = Files.list(dir.resolve("backups"))) {
            assertEquals(1, backups.count());
        }
    }

    @Test
    void anExistingGroupFolderIsNeverOverwritten() throws Exception {
        write("modules/chat/config.yml", "old\n");
        write("modules/community/chat/config.yml", "new\n");
        assertNull(ModuleLayout.migrate(dir, s -> { }, s -> { }));
        assertEquals("new\n", Files.readString(dir.resolve("modules/community/chat/config.yml")));
        assertEquals("old\n", Files.readString(dir.resolve("modules/chat/config.yml")));
    }

    @Test
    void aFreshFolderNeedsNoBackup() {
        assertNull(ModuleLayout.migrate(dir, s -> { }, s -> { }));
        assertFalse(Files.exists(dir.resolve("backups")));
    }

    @Test
    void dataFilesFollowTheGroupFolderAndStillFindTheirOldLocations() throws Exception {
        write("data/clans/clans.yml", "clans: {}\n");
        ModulePaths.init(s -> { });
        Path resolved = ModulePaths.resolveDataFile(dir, "clans", "clans.yml");
        assertEquals(dir.resolve("data/community/clans/clans.yml"), resolved);
        assertEquals("clans: {}\n", Files.readString(resolved));
    }

    @Test
    void shippedModuleConfigsAreAllOnByDefault() throws Exception {
        for (String module : NexusConfig.MODULE_IDS) {
            try (var in = getClass().getResourceAsStream("/modules/" + module + "/config.yml")) {
                assertNotNull(in, module);
                var yaml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                        new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
                assertTrue(yaml.getBoolean("enabled", false), module + " must ship enabled: true");
            }
        }
        Set<String> groups = new HashSet<>();
        ModuleGroups.ALL.forEach(g -> groups.add(g.key()));
        assertEquals(5, groups.size());
    }

    @Test
    void itemeditMovesFromAdminToItemsAfterABackup() throws Exception {
        write("modules/admin/itemedit/config.yml", "enabled: true\nlore-lines: 7\n");
        write("data/admin/itemedit/items.yml", "saved: {}\n");

        Path backup = ModuleLayout.migrate(dir, s -> { }, s -> { });

        assertNotNull(backup);
        assertEquals("enabled: true\nlore-lines: 7\n", Files.readString(dir.resolve("modules/items/itemedit/config.yml")));
        assertEquals("saved: {}\n", Files.readString(dir.resolve("data/items/itemedit/items.yml")));
        assertFalse(Files.exists(dir.resolve("modules/admin/itemedit")));
        assertEquals("saved: {}\n", Files.readString(backup.resolve("data/admin/itemedit/items.yml")));
    }

    @Test
    void theKitsFileMovesFromTheToolkitDataFolderWithABackup() throws Exception {
        write("data/travel/toolkit/kits.yml", "starter: {cooldown: 0}\n");

        Path file = ModulePaths.resolveDataFile(dir, "kits", "kits.yml");

        assertEquals(dir.resolve("data/items/kits/kits.yml"), file);
        assertEquals("starter: {cooldown: 0}\n", Files.readString(file));
        assertFalse(Files.exists(dir.resolve("data/travel/toolkit/kits.yml")));
    }

    @Test
    void theKitsBackupIsTakenBeforeTheFileMoves() throws Exception {
        write("data/travel/toolkit/kits.yml", "starter: {cooldown: 0}\n");

        Path backup = ModulePaths.backupBeforeMigration(dir);

        assertNotNull(backup);
        assertEquals("starter: {cooldown: 0}\n", Files.readString(backup.resolve("data/travel/toolkit/kits.yml")));
    }
}
