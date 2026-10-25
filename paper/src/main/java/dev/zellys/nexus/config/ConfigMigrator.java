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

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class ConfigMigrator {
    private static final String[] MODULE_TEMPLATES = {
            "auth", "antibot", "toolkit", "ban", "join", "chat", "clans", "inventory",
            "itemedit", "tab", "integrations", "updater", "debug",
            "servercontrol", "whitelist", "motd", "jail", "thor", "homes", "warps"
    };

    private ConfigMigrator() {
    }

    public static void migrate(JavaPlugin plugin) {
        ModulePaths.init(plugin.getLogger()::warning);
        plugin.saveDefaultConfig();
        upgrade(plugin.getConfig(), plugin.getLogger()::warning);
        plugin.saveConfig();

        File dataFolder = plugin.getDataFolder();
        Path modulesDir = dataFolder.toPath().resolve("modules");
        try {
            Files.createDirectories(modulesDir);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not create the modules directory " + modulesDir + ": " + e.getMessage());
        }

        migrateModuleConfigs(plugin, modulesDir.toFile());
        migrateModuleDataFiles(dataFolder.toPath(), modulesDir);
        if (plugin.getConfig().contains("modules", true)) {
            plugin.getConfig().set("modules", null);
            plugin.saveConfig();
            plugin.getLogger().info("Moved the module toggles into modules/<module>/config.yml.");
        }
    }

    static void migrateModuleConfigs(JavaPlugin plugin, File modulesDir) {
        for (String module : MODULE_TEMPLATES) {
            File moduleSubdir = new File(modulesDir, module);
            try {
                Files.createDirectories(moduleSubdir.toPath());
            } catch (IOException e) {
                plugin.getLogger().warning("Could not create the module directory " + moduleSubdir + ": " + e.getMessage());
                continue;
            }

            File legacyFile = new File(modulesDir, module + ".yml");
            File targetConfig = new File(moduleSubdir, "config.yml");

            if (legacyFile.exists()) {
                ModulePaths.migrateFile(legacyFile.toPath(), targetConfig.toPath());
            }
            boolean created = false;
            if (!targetConfig.exists()) {
                plugin.saveResource("modules/" + module + "/config.yml", false);
                created = true;
            }
            YamlConfiguration moduleYaml = YamlConfiguration.loadConfiguration(targetConfig);
            boolean explicitEnabled = moduleYaml.contains("enabled", true);
            if (!explicitEnabled || created) {
                boolean enabled = plugin.getConfig().getBoolean("modules." + module + ".enabled", false);
                moduleYaml.set("enabled", enabled);
                try {
                    moduleYaml.save(targetConfig);
                } catch (IOException e) {
                    plugin.getLogger().warning("Could not write the enabled toggle to " + targetConfig + ": " + e.getMessage());
                }
            }
        }
    }

    static void migrateModuleDataFiles(Path dataFolder, Path modulesDir) {
        ModulePaths.migrateAll(dataFolder);
    }

    static void upgrade(FileConfiguration config) {
        upgrade(config, s -> {});
    }

    static void upgrade(FileConfiguration config, Consumer<String> warn) {
        config.options().copyDefaults(true);
        config.set("use_dialogs", null);
        config.set("dialogs", null);
        config.set("gui-mode", null);
        if (!config.contains("bedrock_forms", true)) {
            config.set("bedrock_forms", true);
        }
        if (!config.contains("setup_notice", true)) {
            config.set("setup_notice", true);
        }
        if (!config.contains("apply_recommended_on_start", true)) {
            config.set("apply_recommended_on_start", false);
        }
        if (!config.contains("admin_tiers.enabled", true)) {
            config.set("admin_tiers.enabled", false);
        }
        if (config.getInt("config-version", 1) < 3) {
            config.set("config-version", 3);
        }
    }
}
