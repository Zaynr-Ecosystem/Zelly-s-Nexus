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

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import dev.zellys.nexus.config.NexusConfig.*;

/** Typed reads of a module section with the legacy root-config fallback, shared by the config section readers. */
final class ConfigReads {
    private ConfigReads() {
    }

    static ConfigurationSection resolveModuleSection(File dataFolder, FileConfiguration rootConfig, String moduleName) {
        if (dataFolder != null) {
            File moduleConfig = ModuleLayout.configFile(dataFolder, moduleName);
            if (moduleConfig.exists()) {
                YamlConfiguration moduleYaml = YamlConfiguration.loadConfiguration(moduleConfig);
                if (moduleYaml.isConfigurationSection(moduleName)) {
                    return moduleYaml.getConfigurationSection(moduleName);
                }
                return moduleYaml;
            }

            File legacyFile = new File(new File(dataFolder, "modules"), moduleName + ".yml");
            if (legacyFile.exists()) {
                YamlConfiguration moduleYaml = YamlConfiguration.loadConfiguration(legacyFile);
                if (moduleYaml.isConfigurationSection(moduleName)) {
                    return moduleYaml.getConfigurationSection(moduleName);
                }
                return moduleYaml;
            }
        }
        if (rootConfig != null && rootConfig.isConfigurationSection(moduleName)) {
            return rootConfig.getConfigurationSection(moduleName);
        }
        return null;
    }

    static boolean hasKey(ConfigurationSection sec, FileConfiguration root, String prefix, String path) {
        return (sec != null && sec.contains(path)) || (root != null && root.contains(prefix + "." + path));
    }

    static int getInt(ConfigurationSection sec, FileConfiguration root, String prefix, String path, int def) {
        if (sec != null && sec.contains(path)) {
            return sec.getInt(path, def);
        }
        if (root != null && root.contains(prefix + "." + path)) {
            return root.getInt(prefix + "." + path, def);
        }
        return def;
    }

    static long getLong(ConfigurationSection sec, FileConfiguration root, String prefix, String path, long def) {
        if (sec != null && sec.contains(path)) {
            return sec.getLong(path, def);
        }
        if (root != null && root.contains(prefix + "." + path)) {
            return root.getLong(prefix + "." + path, def);
        }
        return def;
    }

    static boolean getBoolean(ConfigurationSection sec, FileConfiguration root, String prefix, String path, boolean def) {
        if (sec != null && sec.contains(path)) {
            return sec.getBoolean(path, def);
        }
        if (root != null && root.contains(prefix + "." + path)) {
            return root.getBoolean(prefix + "." + path, def);
        }
        return def;
    }

    static String getString(ConfigurationSection sec, FileConfiguration root, String prefix, String path, String def) {
        if (sec != null && sec.contains(path)) {
            return sec.getString(path, def);
        }
        if (root != null && root.contains(prefix + "." + path)) {
            return root.getString(prefix + "." + path, def);
        }
        return def;
    }

    static <E extends Enum<E>> E getEnum(ConfigurationSection sec, FileConfiguration root, String prefix, String path, E def) {
        String raw = null;
        if (sec != null && sec.contains(path)) {
            raw = sec.getString(path);
        } else if (root != null && root.contains(prefix + "." + path)) {
            raw = root.getString(prefix + "." + path);
        }
        if (raw == null) {
            return def;
        }
        for (E constant : def.getDeclaringClass().getEnumConstants()) {
            if (constant.name().equals(raw.trim().toUpperCase(Locale.ROOT))) {
                return constant;
            }
        }
        return def;
    }

    static int intValue(Object value, int def) {
        return value instanceof Number number ? number.intValue() : def;
    }

    static float floatValue(Object value, float def) {
        return value instanceof Number number ? number.floatValue() : def;
    }

    static String stringValue(Object value) {
        return value != null ? String.valueOf(value) : "";
    }

    static List<String> stringList(Object value) {
        if (!(value instanceof List<?> list)) {
            return List.of();
        }
        List<String> out = new ArrayList<>(list.size());
        for (Object item : list) {
            out.add(String.valueOf(item));
        }
        return List.copyOf(out);
    }

    static boolean moduleEnabled(File dataFolder, FileConfiguration rootConfig, String moduleName) {
        if (dataFolder != null) {
            File moduleConfig = ModuleLayout.configFile(dataFolder, moduleName);
            if (moduleConfig.exists()) {
                return moduleEnabled(YamlConfiguration.loadConfiguration(moduleConfig), moduleName);
            }
            File legacyFile = new File(new File(dataFolder, "modules"), moduleName + ".yml");
            if (legacyFile.exists()) {
                return moduleEnabled(YamlConfiguration.loadConfiguration(legacyFile), moduleName);
            }
        }
        if (rootConfig != null) {
            return moduleEnabled(rootConfig, moduleName);
        }
        return false;
    }

    private static boolean moduleEnabled(FileConfiguration config, String moduleName) {
        if (config.contains("enabled")) {
            return config.getBoolean("enabled");
        }
        ConfigurationSection nested = config.getConfigurationSection(moduleName);
        if (nested != null && nested.contains("enabled")) {
            return nested.getBoolean("enabled");
        }
        return config.getBoolean("modules." + moduleName + ".enabled", false);
    }
}
