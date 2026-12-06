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

import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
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

    private static final int SAFE_PASSWORD_LENGTH = 8;

    public static final List<String> RECOMMENDED_MODULES = List.of(
            "auth", "antibot", "ban", "inventory", "clans",
            "itemedit", "toolkit", "homes", "warps", "integrations"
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
        return List.copyOf(targets);
    }

    public static Result apply(Plugin plugin, String target, boolean force) {
        String normalized = normalize(target);
        if (normalized == null) {
            return Result.UNKNOWN_TARGET;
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
        if (!save(plugin, config, "config.yml") || !save(plugin, backup, "backups/recommended-backup.yml")) {
            return Result.FAILED;
        }
        ConsoleLog.info(plugin, TranslationKey.CONSOLE_RECOMMENDED_APPLIED_GLOBAL);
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
        safeFixes(moduleConfig, module).forEach((path, safe) -> {
            if (!backup.contains(MODULES + "." + module + ".values." + path)) {
                backup.set(MODULES + "." + module + ".values." + path, moduleConfig.get(path));
            }
            moduleConfig.set(path, safe);
        });
        config.set(marker, true);
        if (!save(plugin, moduleConfig, moduleFile(plugin, module)) || !save(plugin, config, "config.yml")
                || !save(plugin, backup, "backups/recommended-backup.yml")) {
            return Result.FAILED;
        }
        ConsoleLog.info(plugin, TranslationKey.CONSOLE_RECOMMENDED_APPLIED_MODULE, module);
        return Result.APPLIED;
    }

    public static Result undo(Plugin plugin, String target) {
        String normalized = normalize(target);
        if (normalized == null) {
            return Result.UNKNOWN_TARGET;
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
        if (!save(plugin, config, "config.yml") || !save(plugin, backup, "backups/recommended-backup.yml")) {
            return Result.FAILED;
        }
        ConsoleLog.info(plugin, TranslationKey.CONSOLE_RECOMMENDED_RESTORED_GLOBAL);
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
        ConfigurationSection values = backup.getConfigurationSection(MODULES + "." + module + ".values");
        if (values != null) {
            YamlConfiguration moduleConfig = moduleConfig(plugin, module);
            if (moduleConfig == null) {
                return Result.FAILED;
            }
            values.getValues(true).forEach((key, value) -> {
                if (!(value instanceof ConfigurationSection)) {
                    moduleConfig.set(key, value);
                }
            });
            if (!save(plugin, moduleConfig, moduleFile(plugin, module))) {
                return Result.FAILED;
            }
            backup.set(MODULES + "." + module + ".values", null);
        }
        config.set(marker, null);
        backup.set(path, null);
        ConfigurationSection section = backup.getConfigurationSection(MODULES + "." + module);
        if (section != null && section.getKeys(false).isEmpty()) {
            backup.set(MODULES + "." + module, null);
        }
        if (!save(plugin, config, "config.yml") || !save(plugin, backup, "backups/recommended-backup.yml")) {
            return Result.FAILED;
        }
        ConsoleLog.info(plugin, TranslationKey.CONSOLE_RECOMMENDED_RESTORED_MODULE, module);
        return Result.UNDONE;
    }

    private static final String UNSAFE_NOTIFIED = "unsafe_defaults_notified";

    /** Settings an existing install still holds that the shipped defaults no longer use; never changes them. */
    static List<String> unsafeDefaults(Plugin plugin) {
        List<String> unsafe = new ArrayList<>();
        Object minLength = setting(plugin, "auth", "min-password-length");
        if (minLength instanceof Number number && number.intValue() < 8) {
            unsafe.add("auth.min-password-length=" + number);
        }
        if (Boolean.TRUE.equals(setting(plugin, "auth", "premium.proxy-trust"))) {
            unsafe.add("auth.premium.proxy-trust=true");
        }
        if (Boolean.TRUE.equals(setting(plugin, "inventory", "inspector.allow-modification"))) {
            unsafe.add("inventory.inspector.allow-modification=true");
        }
        for (String url : List.of("help-url", "appeal-url", "store-url", "discord-url")) {
            String value = rootConfig(plugin).getString("screens.links." + url, "");
            if (value.contains("example.")) {
                unsafe.add("screens.links." + url + "=" + value);
            }
        }
        return unsafe;
    }

    /** Risky values still set in a module, as config path to the safe value that Recommended writes. */
    static Map<String, Object> safeFixes(YamlConfiguration yaml, String module) {
        Map<String, Object> fixes = new LinkedHashMap<>();
        if ("auth".equals(module)) {
            String length = presentPath(yaml, module, "min-password-length");
            if (length != null && yaml.getInt(length) < SAFE_PASSWORD_LENGTH) {
                fixes.put(length, SAFE_PASSWORD_LENGTH);
            }
            String trust = presentPath(yaml, module, "premium.proxy-trust");
            if (trust != null && yaml.getBoolean(trust)) {
                fixes.put(trust, false);
            }
        } else if ("inventory".equals(module)) {
            String modify = presentPath(yaml, module, "inspector.allow-modification");
            if (modify != null && yaml.getBoolean(modify)) {
                fixes.put(modify, false);
            }
        }
        return fixes;
    }

    private static String presentPath(YamlConfiguration yaml, String module, String path) {
        if (yaml.contains(path)) {
            return path;
        }
        return yaml.contains(module + "." + path) ? module + "." + path : null;
    }

    private static Object setting(Plugin plugin, String module, String path) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(moduleFile(plugin, module));
        return yaml.contains(path) ? yaml.get(path) : yaml.get(module + "." + path);
    }

    /** One console line, once per install, naming the unsafe values still set. */
    private static void noticeUnsafeDefaults(Plugin plugin) {
        YamlConfiguration config = rootConfig(plugin);
        if (config.getBoolean(UNSAFE_NOTIFIED, false)) {
            return;
        }
        List<String> unsafe = unsafeDefaults(plugin);
        if (unsafe.isEmpty()) {
            return;
        }
        Translator translator = new Translator(config.getString("language", "en"));
        plugin.getLogger().info(translator.get(TranslationKey.SETUP_UNSAFE_DEFAULTS, String.join(", ", unsafe)));
        config.set(UNSAFE_NOTIFIED, true);
        save(plugin, config, "config.yml");
    }

    public static boolean applyOnStart(Plugin plugin) {
        noticeUnsafeDefaults(plugin);
        YamlConfiguration config = rootConfig(plugin);
        if (!config.getBoolean("apply_recommended_on_start", false)) {
            return false;
        }
        ConsoleLog.info(plugin, TranslationKey.CONSOLE_RECOMMENDED_ON_START);
        Result result = apply(plugin, ALL, true);
        if (result == Result.FAILED) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_RECOMMENDED_ON_START_FAILED);
            return false;
        }
        config.set("apply_recommended_on_start", false);
        save(plugin, config, "config.yml");
        return true;
    }

    /** Writes the module's enabled flag; returns the previous value, or null when the module is unknown or its file cannot be saved. */
    public static Boolean setEnabled(Plugin plugin, String module, boolean enabled) {
        YamlConfiguration moduleConfig = moduleConfig(plugin, module);
        if (moduleConfig == null) {
            return null;
        }
        boolean was = moduleConfig.getBoolean("enabled", false);
        if (was == enabled) {
            return was;
        }
        moduleConfig.set("enabled", enabled);
        return save(plugin, moduleConfig, moduleFile(plugin, module)) ? was : null;
    }

    /** The first-start guide is pending until the owner finishes or answers it; switching modules on and off never reopens it. */
    public static boolean setupPending(Plugin plugin) {
        YamlConfiguration config = rootConfig(plugin);
        if (!config.getBoolean("setup_notice", true)) {
            return false;
        }
        if (config.getBoolean(marker(plugin, ALL), false)) {
            return false;
        }
        return !dev.zellys.nexus.setup.SetupState.load(plugin).completed();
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
        return ModuleLayout.configFile(plugin.getDataFolder(), module);
    }

    private static YamlConfiguration moduleConfig(Plugin plugin, String module) {
        File file = moduleFile(plugin, module);
        if (!file.exists()) {
            if (plugin.getResource("modules/" + module + "/config.yml") == null) {
                return null;
            }
            ModuleLayout.saveDefault(plugin, module);
        }
        return YamlConfiguration.loadConfiguration(file);
    }

    private static YamlConfiguration backup(Plugin plugin) {
        return YamlConfiguration.loadConfiguration(ModulePaths.recommendedBackupFile(plugin.getDataFolder().toPath()).toFile());
    }

    private static boolean save(Plugin plugin, YamlConfiguration yaml, String name) {
        return save(plugin, yaml, new File(plugin.getDataFolder(), name));
    }

    private static boolean save(Plugin plugin, YamlConfiguration yaml, File file) {
        try {
            if (file.getParentFile() != null) {
                file.getParentFile().mkdirs();
            }
            yaml.save(file);
            return true;
        } catch (IOException e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_FILE_SAVE_FAILED, file, e.getMessage());
            return false;
        }
    }
}
