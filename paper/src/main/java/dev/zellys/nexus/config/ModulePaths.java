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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
            new DataFile("toolkit", "kits.yml"),
            new DataFile("toolkit", "mail.yml"),
            new DataFile("toolkit", "jailed.yml"),
            new DataFile("toolkit", "lastseen.yml"),
            new DataFile("toolkit", "nicknames.yml")
    );

    private static Consumer<String> logger = Logger.getLogger("ZellysNexus")::warning;

    private ModulePaths() {
    }

    public static void init(Consumer<String> warn) {
        if (warn != null) {
            logger = warn;
        }
    }

    public static Path resolveDataFile(Path dataFolder, String module, String filename) {
        Path target = dataFolder.resolve("modules").resolve(module).resolve(filename);
        Path legacy = dataFolder.resolve(filename);
        if (Files.exists(target)) {
            if (Files.exists(legacy)) {
                logger.accept("Both the legacy file " + legacy + " and the new file " + target + " exist; using " + target + ".");
            }
            return target;
        }
        if (!Files.exists(legacy)) {
            return target;
        }
        migrateFile(legacy, target);
        return Files.exists(target) ? target : legacy;
    }

    public static Path resolveModuleDir(Path dataFolder, String module) {
        Path moduleDir = dataFolder.resolve("modules").resolve(module);
        createDirectories(moduleDir);
        return moduleDir;
    }

    public static void migrateAll(Path dataFolder) {
        for (DataFile file : DATA_FILES) {
            resolveDataFile(dataFolder, file.module(), file.filename());
        }
    }

    public static boolean migrateFile(Path source, Path target) {
        if (!Files.exists(source)) {
            return false;
        }
        if (Files.exists(target)) {
            logger.accept("Both the legacy file " + source + " and the new file " + target + " exist; using " + target + ".");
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
            logger.accept("Migrated " + source + " to " + target + "; the legacy copy is kept at " + migrated + ".");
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
