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
import dev.zellys.nexus.common.boot.ModuleGroups;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.plugin.Plugin;

/**
 * Where a module lives on disk: {@code modules/<group>/<module>/} for its settings and {@code data/<group>/<module>/}
 * for its data. The group is the one of {@link ModuleGroups}, so folders follow the same order as the boot list and menus.
 */
public final class ModuleLayout {
    public static final String MODULES_DIR = "modules";
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private ModuleLayout() {
    }

    public static Path moduleDir(Path dataFolder, String module) {
        return dataFolder.resolve(MODULES_DIR).resolve(ModuleGroups.of(module).key()).resolve(module);
    }

    public static File moduleDir(File dataFolder, String module) {
        return moduleDir(dataFolder == null ? Path.of("") : dataFolder.toPath(), module).toFile();
    }

    public static File configFile(File dataFolder, String module) {
        return new File(moduleDir(dataFolder, module), "config.yml");
    }

    public static Path dataDir(Path dataFolder, String module) {
        return dataFolder.resolve(ModulePaths.DATA_DIR).resolve(ModuleGroups.of(module).key()).resolve(module);
    }

    /** Modules that changed group: the group they used to live in (KIT-1: itemedit left "admin" for "items"). */
    private static final Map<String, String> PREVIOUS_GROUP = Map.of("itemedit", "admin");

    /** Where a module lived before it changed group, or null when it never moved. */
    public static Path previousModuleDir(Path dataFolder, String module) {
        String group = PREVIOUS_GROUP.get(module);
        return group == null ? null : dataFolder.resolve(MODULES_DIR).resolve(group).resolve(module);
    }

    /** Where the data of a module lived before it changed group, or null when it never moved. */
    public static Path previousDataDir(Path dataFolder, String module) {
        String group = PREVIOUS_GROUP.get(module);
        return group == null ? null : dataFolder.resolve(ModulePaths.DATA_DIR).resolve(group).resolve(module);
    }

    /** Where the same module lived before the groups: {@code modules/<module>/}. */
    public static Path legacyModuleDir(Path dataFolder, String module) {
        return dataFolder.resolve(MODULES_DIR).resolve(module);
    }

    /** Where the data of a module lived before the groups: {@code data/<module>/}. */
    public static Path legacyDataDir(Path dataFolder, String module) {
        return dataFolder.resolve(ModulePaths.DATA_DIR).resolve(module);
    }

    /** Writes the shipped default config of the module into its folder when the file is missing. */
    public static boolean saveDefault(Plugin plugin, String module) {
        File target = configFile(plugin.getDataFolder(), module);
        if (target.exists()) {
            return true;
        }
        try (InputStream in = plugin.getResource(MODULES_DIR + "/" + module + "/config.yml")) {
            if (in == null) {
                return false;
            }
            Files.createDirectories(target.toPath().getParent());
            Files.copy(in, target.toPath());
            return true;
        } catch (IOException e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_MODULELAYOUT_DEFAULTS_FAILED, module, target, e.getMessage());
            return false;
        }
    }

    /**
     * Moves the folders of the flat layout into their group, after a timestamped backup of everything that will move.
     * Nothing is overwritten: when the target already exists the old folder stays and a warning says so. Returns the
     * backup folder, or null when there was nothing to move (or the backup failed, in which case nothing is moved).
     */
    public static Path migrate(Path dataFolder, Consumer<String> info, Consumer<String> warn) {
        List<Path[]> moves = new ArrayList<>();
        for (String module : ModuleGroups.orderedIds()) {
            addMove(moves, legacyModuleDir(dataFolder, module), moduleDir(dataFolder, module));
            addMove(moves, legacyDataDir(dataFolder, module), dataDir(dataFolder, module));
            addMove(moves, previousModuleDir(dataFolder, module), moduleDir(dataFolder, module));
            addMove(moves, previousDataDir(dataFolder, module), dataDir(dataFolder, module));
        }
        if (moves.isEmpty()) {
            return null;
        }
        Path backup = dataFolder.resolve(ModulePaths.BACKUPS_DIR).resolve(STAMP.format(LocalDateTime.now()) + "_pre-module-groups");
        try {
            for (Path[] move : moves) {
                BackupCopy.copyTree(move[0], backup.resolve(dataFolder.relativize(move[0]).toString()));
            }
        } catch (IOException e) {
            warn.accept("Could not back up the module folders to " + backup + ": " + e.getMessage() + "; nothing was moved.");
            return null;
        }
        info.accept("Backed up " + moves.size() + " module folders to " + backup + " before grouping them.");
        for (Path[] move : moves) {
            try {
                Files.createDirectories(move[1].getParent());
                Files.move(move[0], move[1]);
                info.accept("Moved " + dataFolder.relativize(move[0]) + " to " + dataFolder.relativize(move[1]) + ".");
            } catch (IOException e) {
                warn.accept("Could not move " + move[0] + " to " + move[1] + ": " + e.getMessage() + "; keeping the old folder.");
            }
        }
        return backup;
    }

    private static void addMove(List<Path[]> moves, Path from, Path to) {
        if (from == null || !Files.isDirectory(from)) {
            return;
        }
        if (Files.exists(to)) {
            return;
        }
        moves.add(new Path[] {from, to});
    }
}
