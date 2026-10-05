/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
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

import java.io.File;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class ConfigMigrator {
    private static final String[] MODULE_TEMPLATES = {
            "auth", "antibot", "toolkit", "chat", "clans", "itemedit", "tab"
    };

    private ConfigMigrator() {
    }

    public static void migrate(JavaPlugin plugin) {
        plugin.saveDefaultConfig();
        upgrade(plugin.getConfig());
        plugin.saveConfig();

        File modulesDir = new File(plugin.getDataFolder(), "modules");
        if (!modulesDir.exists()) {
            modulesDir.mkdirs();
        }

        File oldEssentials = new File(modulesDir, "essentials.yml");
        File newToolkit = new File(modulesDir, "toolkit.yml");
        if (oldEssentials.exists() && !newToolkit.exists()) {
            try {
                java.nio.file.Files.copy(oldEssentials.toPath(), newToolkit.toPath());
            } catch (java.io.IOException e) {
                plugin.getLogger().warning("Failed to migrate essentials.yml to toolkit.yml");
            }
        }

        for (String module : MODULE_TEMPLATES) {
            File moduleFile = new File(modulesDir, module + ".yml");
            if (!moduleFile.exists()) {
                plugin.saveResource("modules/" + module + ".yml", false);
            }
        }
    }

    static void upgrade(FileConfiguration config) {
        config.options().copyDefaults(true);
        if (config.getInt("config-version", 1) < 2) {
            config.set("config-version", 2);
        }
    }
}
