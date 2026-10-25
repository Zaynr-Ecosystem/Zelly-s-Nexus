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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

public final class RecommendedService {
    public static final String CONFIG = "config";
    public static final String MODULES = "modules";
    public static final String ALL = "all";

    public static final List<String> RECOMMENDED_MODULES = List.of(
            "auth", "antibot", "ban", "join", "chat", "inventory", "clans",
            "itemedit", "tab", "toolkit"
    );

    public static final Map<String, Object> RECOMMENDED_CONFIG = recommendedConfig();

    public enum Result {
        APPLIED,
        ALREADY,
        UNDONE,
        NOTHING_TO_UNDO,
        UNKNOWN_TARGET,
        FAILED
    }

    private RecommendedService() {
    }

    private static Map<String, Object> recommendedConfig() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("bedrock_forms", true);
        values.put("setup_notice", true);
        values.put("apply_recommended_on_start", false);
        values.put("admin_tiers.enabled", false);
        return values;
    }

    public static List<String> targets() {
        Set<String> targets = new LinkedHashSet<>();
        targets.add(ALL);
        targets.add(CONFIG);
        targets.add(MODULES);
        targets.addAll(NexusConfig.MODULE_IDS);
        return List.copyOf(targets);
    }

    public static boolean isModule(String target) {
        return target != null && NexusConfig.MODULE_IDS.contains(target.toLowerCase(Locale.ROOT));
    }

    public static Result apply(Plugin plugin, String target, boolean force) {
        String normalized = normalize(target);
        if (normalized == null) {
            return Result.UNKNOWN_TARGET;
        }
        if (isModule(normalized)) {
            return applyModule(plugin, normalized, force);
        }
        if (CONFIG.equals(normalized)) {
            return applyConfig(plugin, force);
        }
        if (MODULES.equals(normalized)) {
            boolean applied = false;
            for (String module : RECOMMENDED_MODULES) {
                Result result = applyModule(plugin, module, force);
                if (result == Result.FAILED) {
                    return Result.FAILED;
                }
                applied |= result == Result.APPLIED;
            }
            return applied ? Result.APPLIED : Result.ALREADY;
        }
        if (ALL.equals(normalized)) {
            Result config = applyConfig(plugin, force);
            if (config == Result.FAILED) {
                return Result.FAILED;
            }
            Result modules = apply(plugin, MODULES, force);
            if (modules == Result.FAILED) {
                return Result.FAILED;
            }
            return config == Result.APPLIED || modules == Result.APPLIED ? Result.APPLIED : Result.ALREADY;
        }
        return Result.UNKNOWN_TARGET;
    }

    private static Result applyConfig(Plugin plugin, boolean force) {
        YamlConfiguration config = rootConfig(plugin);
        String marker = marker(plugin, CONFIG);
        if (config.getBoolean(marker, false) && !force) {
            return Result.ALREADY;
        }
        YamlConfiguration backup = backup(plugin);
        for (Map.Entry<String, Object> entry : RECOMMENDED_CONFIG.entrySet()) {
            if (!backup.contains(CONFIG + "." + entry.getKey())) {
                backup.set(CONFIG + "." + entry.getKey(), config.get(entry.getKey(), entry.getValue()));
            }
            config.set(entry.getKey(), entry.getValue());
        }
        config.set(marker, true);
        if (!save(plugin, config, "config.yml") || !save(plugin, backup, "recommended-backup.yml")) {
            return Result.FAILED;
        }
        plugin.getLogger().info("Applied the recommended global configuration.");
        return Result.APPLIED;
    }

    private static Result applyModule(Plugin plugin, String module, boolean force) {
        YamlConfiguration config = rootConfig(plugin);
        String marker = markerFor(plugin, module);
        if (config.getBoolean(marker, false) && !force) {
            return Result.ALREADY;
        }
        YamlConfiguration moduleConfig = moduleConfig(plugin, module);
        if (moduleConfig == null) {
            return Result.FAILED;
        }
        YamlConfiguration backup = backup(plugin);
        if (!backup.contains(MODULES + "." + module + ".enabled")) {
            backup.set(MODULES + "." + module + ".enabled", moduleConfig.get("enabled", false));
        }
        moduleConfig.set("enabled", true);
        config.set(marker, true);
        if (!save(plugin, moduleConfig, moduleFile(plugin, module)) || !save(plugin, config, "config.yml")
                || !save(plugin, backup, "recommended-backup.yml")) {
            return Result.FAILED;
        }
        plugin.getLogger().info("Applied the recommended values of the module " + module + ".");
        return Result.APPLIED;
    }

    public static Result undo(Plugin plugin, String target) {
        String normalized = normalize(target);
        if (normalized == null) {
            return Result.UNKNOWN_TARGET;
        }
        if (isModule(normalized)) {
            return undoModule(plugin, normalized);
        }
        if (CONFIG.equals(normalized)) {
            return undoConfig(plugin);
        }
        if (MODULES.equals(normalized)) {
            boolean restored = false;
            for (String module : RECOMMENDED_MODULES) {
                Result result = undoModule(plugin, module);
                if (result == Result.FAILED) {
                    return Result.FAILED;
                }
                restored |= result == Result.UNDONE;
            }
            return restored ? Result.UNDONE : Result.NOTHING_TO_UNDO;
        }
        if (ALL.equals(normalized)) {
            Result config = undoConfig(plugin);
            if (config == Result.FAILED) {
                return Result.FAILED;
            }
            Result modules = undo(plugin, MODULES);
            if (modules == Result.FAILED) {
                return Result.FAILED;
            }
            return config == Result.UNDONE || modules == Result.UNDONE ? Result.UNDONE : Result.NOTHING_TO_UNDO;
        }
        return Result.UNKNOWN_TARGET;
    }

    private static Result undoConfig(Plugin plugin) {
        YamlConfiguration backup = backup(plugin);
        ConfigurationSection section = backup.getConfigurationSection(CONFIG);
        YamlConfiguration config = rootConfig(plugin);
        String marker = marker(plugin, CONFIG);
        if (section == null && !config.getBoolean(marker, false)) {
            return Result.NOTHING_TO_UNDO;
        }
        if (section != null) {
            for (String key : section.getKeys(false)) {
                config.set(key, section.get(key));
            }
        }
        config.set(marker, null);
        backup.set(CONFIG, null);
        if (!save(plugin, config, "config.yml") || !save(plugin, backup, "recommended-backup.yml")) {
            return Result.FAILED;
        }
        plugin.getLogger().info("Restored the global configuration saved before the recommended setup.");
        return Result.UNDONE;
    }

    private static Result undoModule(Plugin plugin, String module) {
        YamlConfiguration backup = backup(plugin);
        String path = MODULES + "." + module + ".enabled";
        YamlConfiguration config = rootConfig(plugin);
        String marker = markerFor(plugin, module);
        if (!backup.contains(path) && !config.getBoolean(marker, false)) {
            return Result.NOTHING_TO_UNDO;
        }
        if (backup.contains(path)) {
            YamlConfiguration moduleConfig = moduleConfig(plugin, module);
            if (moduleConfig == null) {
                return Result.FAILED;
            }
            moduleConfig.set("enabled", backup.get(path));
            if (!save(plugin, moduleConfig, moduleFile(plugin, module))) {
                return Result.FAILED;
            }
        }
        config.set(marker, null);
        backup.set(path, null);
        ConfigurationSection section = backup.getConfigurationSection(MODULES + "." + module);
        if (section != null && section.getKeys(false).isEmpty()) {
            backup.set(MODULES + "." + module, null);
        }
        if (!save(plugin, config, "config.yml") || !save(plugin, backup, "recommended-backup.yml")) {
            return Result.FAILED;
        }
        plugin.getLogger().info("Restored the module " + module + " to the state saved before the recommended setup.");
        return Result.UNDONE;
    }

    public static boolean applyOnStart(Plugin plugin) {
        YamlConfiguration config = rootConfig(plugin);
        if (!config.getBoolean("apply_recommended_on_start", false)) {
            return false;
        }
        plugin.getLogger().info("apply_recommended_on_start is true; applying the recommended setup.");
        Result result = apply(plugin, ALL, true);
        if (result == Result.FAILED) {
            plugin.getLogger().warning("The recommended setup could not be applied on start.");
            return false;
        }
        config.set("apply_recommended_on_start", false);
        save(plugin, config, "config.yml");
        return true;
    }

    public static boolean setupPending(Plugin plugin) {
        YamlConfiguration config = rootConfig(plugin);
        if (!config.getBoolean("setup_notice", true)) {
            return false;
        }
        if (config.getBoolean(marker(plugin, ALL), false)) {
            return false;
        }
        return !disabledModules(plugin).isEmpty();
    }

    public static List<String> disabledModules(Plugin plugin) {
        List<String> disabled = new ArrayList<>();
        for (String module : RECOMMENDED_MODULES) {
            YamlConfiguration moduleConfig = moduleConfig(plugin, module);
            if (moduleConfig != null && !moduleConfig.getBoolean("enabled", false)) {
                disabled.add(module);
            }
        }
        return disabled;
    }

    public static List<String> disabledModulesAll(Plugin plugin) {
        List<String> disabled = new ArrayList<>();
        for (String module : NexusConfig.MODULE_IDS) {
            YamlConfiguration moduleConfig = moduleConfig(plugin, module);
            if (moduleConfig != null && !moduleConfig.getBoolean("enabled", false)) {
                disabled.add(module);
            }
        }
        return disabled;
    }

    private static String normalize(String target) {
        if (target == null) {
            return null;
        }
        String normalized = target.trim().toLowerCase(Locale.ROOT);
        return normalized.isEmpty() ? null : normalized;
    }

    public static String marker(Plugin plugin, String target) {
        return "recommended_" + target + "_applied";
    }

    private static String markerFor(Plugin plugin, String module) {
        return "recommended_module_" + module + "_applied";
    }

    private static YamlConfiguration rootConfig(Plugin plugin) {
        return YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "config.yml"));
    }

    private static File moduleFile(Plugin plugin, String module) {
        return new File(plugin.getDataFolder(), "modules/" + module + "/config.yml");
    }

    private static YamlConfiguration moduleConfig(Plugin plugin, String module) {
        File file = moduleFile(plugin, module);
        if (!file.exists()) {
            if (plugin.getResource("modules/" + module + "/config.yml") == null) {
                return null;
            }
            plugin.saveResource("modules/" + module + "/config.yml", false);
        }
        return YamlConfiguration.loadConfiguration(file);
    }

    private static YamlConfiguration backup(Plugin plugin) {
        return YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "recommended-backup.yml"));
    }

    private static boolean save(Plugin plugin, YamlConfiguration yaml, String name) {
        return save(plugin, yaml, new File(plugin.getDataFolder(), name));
    }

    private static boolean save(Plugin plugin, YamlConfiguration yaml, File file) {
        try {
            yaml.save(file);
            return true;
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save " + file + ": " + e.getMessage());
            return false;
        }
    }
}
