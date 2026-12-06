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

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.ConsoleLog;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Logger;

public final class ModulePaths {
    public record DataFile(String module, String filename) {
    }

    public static final List<DataFile> DATA_FILES = List.of(
            new DataFile("join", "join-stats.yml"),
            new DataFile("ban", "ban-audit.yml"),
            new DataFile("auth", "auth.yml"),
            new DataFile("clans", "clans.yml"),
            new DataFile("itemedit", "items.yml"),
            new DataFile("antibot", "antibot.yml"),
            new DataFile("toolkit", "spawn.yml"),
            new DataFile("toolkit", "homes.yml"),
            new DataFile("toolkit", "warps.yml"),
            new DataFile("toolkit", "jails.yml"),
            new DataFile("kits", "kits.yml"),
            new DataFile("toolkit", "mail.yml"),
            new DataFile("toolkit", "jailed.yml"),
            new DataFile("toolkit", "lastseen.yml"),
            new DataFile("toolkit", "nicknames.yml"),
            new DataFile("auth", "auth_locations.yml"),
            new DataFile("jail", "jails.yml"),
            new DataFile("jail", "jailed-players.yml"),
            new DataFile("homes", "homes.yml"),
            new DataFile("warps", "warps.yml"),
            new DataFile("economy", "balances.yml")
    );

    public static final String DATA_DIR = "data";
    public static final String LOGS_DIR = "logs";
    public static final String DEBUG_DIR = "debug";
    public static final String BACKUPS_DIR = "backups";
    public static final String LANG_DIR = "lang";
    private static final String RECOMMENDED_BACKUP = "recommended-backup.yml";
    private static final List<String> INVENTORY_DIRS = List.of("snapshots", "state", "pending");
    private static final DateTimeFormatter BACKUP_STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private static Consumer<String> logger = Logger.getLogger("ZellysNexus")::warning;

    private ModulePaths() {
    }

    public static void init(Consumer<String> warn) {
        if (warn != null) {
            logger = warn;
        }
    }

    public static Path resolveDataFile(Path dataFolder, String module, String filename) {
        Path target = ModuleLayout.dataDir(dataFolder, module).resolve(filename);
        boolean anyLegacy = false;
        for (Path legacy : legacyLocations(dataFolder, module, filename)) {
            if (!Files.exists(legacy)) {
                continue;
            }
            anyLegacy = true;
            if (Files.exists(target)) {
                logger.accept(ConsoleLog.text(TranslationKey.CONSOLE_PATHS_BOTH_FILES, legacy, target, target));
                continue;
            }
            migrateFile(legacy, target);
            if (!Files.exists(target)) {
                return legacy;
            }
        }
        return target;
    }

    private static List<Path> legacyLocations(Path dataFolder, String module, String filename) {
        List<Path> places = new ArrayList<>(List.of(ModuleLayout.legacyDataDir(dataFolder, module).resolve(filename),
                ModuleLayout.legacyModuleDir(dataFolder, module).resolve(filename),
                ModuleLayout.moduleDir(dataFolder, module).resolve(filename), dataFolder.resolve(filename)));
        if ("kits".equals(module)) {
            // KIT-1: the kits module took over the kits that lived in the toolkit data folder.
            places.add(ModuleLayout.dataDir(dataFolder, "toolkit").resolve(filename));
            places.add(ModuleLayout.legacyDataDir(dataFolder, "toolkit").resolve(filename));
        }
        return places;
    }

    public static Path logsDir(Path dataFolder) {
        return dataFolder.resolve(LOGS_DIR);
    }

    public static Path debugDir(Path dataFolder) {
        return dataFolder.resolve(LOGS_DIR).resolve(DEBUG_DIR);
    }

    public static Path backupsDir(Path dataFolder) {
        return dataFolder.resolve(BACKUPS_DIR);
    }

    public static Path inventoryDir(Path dataFolder) {
        return ModuleLayout.dataDir(dataFolder, "inventory");
    }

    public static Path recommendedBackupFile(Path dataFolder) {
        return backupsDir(dataFolder).resolve(RECOMMENDED_BACKUP);
    }

    public static void migrateAll(Path dataFolder) {
        backupBeforeMigration(dataFolder);
        for (DataFile file : DATA_FILES) {
            resolveDataFile(dataFolder, file.module(), file.filename());
        }
        for (Path legacyInventory : List.of(ModuleLayout.legacyModuleDir(dataFolder, "inventory"),
                ModuleLayout.moduleDir(dataFolder, "inventory"))) {
            for (String dir : INVENTORY_DIRS) {
                migrateDirectory(legacyInventory.resolve(dir), inventoryDir(dataFolder).resolve(dir));
            }
        }
        migrateDirectory(dataFolder.resolve(DEBUG_DIR), debugDir(dataFolder));
        migrateFile(dataFolder.resolve(RECOMMENDED_BACKUP), recommendedBackupFile(dataFolder));
    }

    public static Path backupBeforeMigration(Path dataFolder) {
        List<Path> sources = new ArrayList<>();
        for (DataFile file : DATA_FILES) {
            if (!Files.exists(ModuleLayout.dataDir(dataFolder, file.module()).resolve(file.filename()))) {
                sources.addAll(legacyLocations(dataFolder, file.module(), file.filename()));
            }
        }
        for (Path legacyInventory : List.of(ModuleLayout.legacyModuleDir(dataFolder, "inventory"),
                ModuleLayout.moduleDir(dataFolder, "inventory"))) {
            for (String dir : INVENTORY_DIRS) {
                sources.add(legacyInventory.resolve(dir));
            }
        }
        sources.add(dataFolder.resolve(DEBUG_DIR));
        sources.add(dataFolder.resolve(RECOMMENDED_BACKUP));
        sources.removeIf(path -> !Files.exists(path));
        if (sources.isEmpty()) {
            return null;
        }
        Path backup = backupsDir(dataFolder).resolve(BACKUP_STAMP.format(LocalDateTime.now()) + "_pre-migration");
        try {
            for (Path source : sources) {
                BackupCopy.copyTree(source, backup.resolve(dataFolder.relativize(source).toString()));
            }
            logger.accept(ConsoleLog.text(TranslationKey.CONSOLE_PATHS_BACKED_UP, backup));
            return backup;
        } catch (IOException e) {
            logger.accept(ConsoleLog.text(TranslationKey.CONSOLE_PATHS_BACKUP_FAILED, backup, e.getMessage()));
            return null;
        }
    }

    static boolean migrateDirectory(Path source, Path target) {
        if (!Files.isDirectory(source)) {
            return false;
        }
        if (Files.exists(target)) {
            logger.accept(ConsoleLog.text(TranslationKey.CONSOLE_PATHS_BOTH_DIRS, source, target, target));
            return false;
        }
        try {
            Files.createDirectories(target.getParent());
            Files.move(source, target);
            logger.accept(ConsoleLog.text(TranslationKey.CONSOLE_PATHS_MIGRATED, source, target));
            return true;
        } catch (IOException e) {
            logger.accept(ConsoleLog.text(TranslationKey.CONSOLE_PATHS_MIGRATE_FAILED, source, target, e.getMessage()));
            return false;
        }
    }

    public static boolean migrateFile(Path source, Path target) {
        if (!Files.exists(source)) {
            return false;
        }
        if (Files.exists(target)) {
            logger.accept(ConsoleLog.text(TranslationKey.CONSOLE_PATHS_BOTH_FILES, source, target, target));
            return true;
        }
        try {
            Files.createDirectories(target.getParent());
            Files.copy(source, target);
            if (Files.size(target) != Files.size(source)) {
                throw new IOException("copied size does not match the source size");
            }
            Path migrated = nextMigratedPath(source);
            Files.move(source, migrated);
            logger.accept(ConsoleLog.text(TranslationKey.CONSOLE_PATHS_MIGRATED_KEPT, source, target, migrated));
            return true;
        } catch (IOException e) {
            logger.accept("Could not migrate " + source + " to " + target + ": " + e.getMessage() + "; keeping the legacy file.");
            return false;
        }
    }

    private static Path nextMigratedPath(Path source) {
        Path candidate = source.resolveSibling(source.getFileName() + ".migrated");
        int suffix = 2;
        while (Files.exists(candidate)) {
            candidate = source.resolveSibling(source.getFileName() + ".migrated-" + suffix);
            suffix++;
        }
        return candidate;
    }

    private static void createDirectories(Path path) {
        try {
            Files.createDirectories(path);
        } catch (IOException e) {
            logger.accept("Could not create the directory " + path + ": " + e.getMessage());
        }
    }
}
