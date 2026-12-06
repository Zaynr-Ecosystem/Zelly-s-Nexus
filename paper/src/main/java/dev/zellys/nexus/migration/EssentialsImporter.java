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
package dev.zellys.nexus.migration;

import dev.zellys.nexus.homes.HomeRecord;
import dev.zellys.nexus.warps.WarpRecord;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class EssentialsImporter {
    public record Result(@NotNull Map<UUID, List<HomeRecord>> homes, @NotNull List<WarpRecord> warps) {
        public int homeCount() {
            return homes.values().stream().mapToInt(List::size).sum();
        }
    }

    private EssentialsImporter() {}

    public static @NotNull Result read(@NotNull File essentialsFolder, @NotNull UnaryOperator<String> worldIdToName) {
        Map<UUID, List<HomeRecord>> homes = new LinkedHashMap<>();
        for (File file : yamlFiles(new File(essentialsFolder, "userdata"))) {
            UUID owner = uuidOf(file);
            if (owner == null) {
                continue;
            }
            ConfigurationSection section = YamlConfiguration.loadConfiguration(file).getConfigurationSection("homes");
            if (section == null) {
                continue;
            }
            List<HomeRecord> list = new ArrayList<>();
            for (String name : section.getKeys(false)) {
                ConfigurationSection home = section.getConfigurationSection(name);
                String world = home == null ? null : worldOf(home, worldIdToName);
                if (world != null) {
                    list.add(new HomeRecord(name, world, home.getDouble("x"), home.getDouble("y"), home.getDouble("z"),
                        (float) home.getDouble("yaw"), (float) home.getDouble("pitch"), false));
                }
            }
            if (!list.isEmpty()) {
                homes.put(owner, list);
            }
        }
        List<WarpRecord> warps = new ArrayList<>();
        for (File file : yamlFiles(new File(essentialsFolder, "warps"))) {
            YamlConfiguration warp = YamlConfiguration.loadConfiguration(file);
            String world = worldOf(warp, worldIdToName);
            if (world != null) {
                String name = warp.getString("name", file.getName().substring(0, file.getName().length() - 4));
                warps.add(new WarpRecord(name, world, warp.getDouble("x"), warp.getDouble("y"), warp.getDouble("z"),
                    (float) warp.getDouble("yaw"), (float) warp.getDouble("pitch")));
            }
        }
        return new Result(homes, warps);
    }

    private static @Nullable String worldOf(@NotNull ConfigurationSection section, @NotNull UnaryOperator<String> worldIdToName) {
        String name = section.getString("world-name");
        if (name != null && !name.isBlank()) {
            return name;
        }
        String world = section.getString("world");
        return world == null || world.isBlank() ? null : worldIdToName.apply(world);
    }

    private static @Nullable UUID uuidOf(@NotNull File file) {
        try {
            return UUID.fromString(file.getName().substring(0, file.getName().length() - 4));
        } catch (IllegalArgumentException notAUuid) {
            return null;
        }
    }

    private static @NotNull List<File> yamlFiles(@NotNull File folder) {
        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml"));
        return files == null ? List.of() : List.of(files);
    }
}
