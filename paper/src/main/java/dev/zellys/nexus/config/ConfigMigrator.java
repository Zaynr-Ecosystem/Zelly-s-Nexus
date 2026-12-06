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
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class ConfigMigrator {
    private static final String[] REMOVED_LEGACY_KEYS = {
            "dialogs", "gui-mode", "commands", "prank-inventory", "prank_inventory", "use_dialogs", "dialog_paged_min_slots"
    };
    private static final String[] MODULE_TEMPLATES = {
            "auth", "antibot", "toolkit", "ban", "join", "chat", "clans", "inventory",
            "itemedit", "kits", "tab", "integrations", "updater", "debug",
            "servercontrol", "motd", "jail", "homes", "warps", "economy", "trades"
    };

    private ConfigMigrator() {
    }

    public static void migrate(JavaPlugin plugin) {
        // Successful migrations are INFO; only failures and conflicts are warnings.
        ModulePaths.init(msg -> {
            if (msg.startsWith("Could not") || msg.startsWith("Both")) {
                plugin.getLogger().warning(msg);
            } else {
                plugin.getLogger().info(msg);
            }
        });
        boolean freshInstall = !new File(plugin.getDataFolder(), "config.yml").exists();
        plugin.saveDefaultConfig();
        if (uppercasePrefix(plugin.getDataFolder().toPath(), plugin.getLogger()::info, plugin.getLogger()::warning)) {
            plugin.reloadConfig();
        }
        upgrade(plugin.getConfig(), plugin.getLogger()::info);
        plugin.saveConfig();

        File dataFolder = plugin.getDataFolder();
        exportLang(plugin, dataFolder.toPath().resolve(ModulePaths.LANG_DIR));
        Path modulesDir = dataFolder.toPath().resolve("modules");
        try {
            Files.createDirectories(modulesDir);
        } catch (IOException e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_MIGRATE_MODULES_DIR, modulesDir, e.getMessage());
        }

        ModuleLayout.migrate(dataFolder.toPath(), plugin.getLogger()::info, plugin.getLogger()::warning);
        migrateModuleConfigs(plugin, modulesDir.toFile());
        if (freshInstall) {
            dev.zellys.nexus.setup.SetupState.load(plugin).markFreshInstall();
            // The MOTD is on by default on a new server: the old bulk-enable cleanup must never switch it off.
            plugin.getConfig().set("p12_motd_checked", true);
            plugin.saveConfig();
        }
        disableUntouchedMotd(plugin, ModuleLayout.moduleDir(dataFolder.toPath(), "motd").resolve("config.yml"));
        migrateModuleDataFiles(dataFolder.toPath(), modulesDir);
        if (migrateScreens(dataFolder.toPath(), plugin.getConfig(), plugin.getLogger()::info, plugin.getLogger()::warning)) {
            plugin.saveConfig();
        }
        backfillBanIds(dataFolder.toPath(), plugin.getLogger()::info, plugin.getLogger()::warning);
        removeRetired(dataFolder.toPath(), plugin.getLogger()::info, plugin.getLogger()::warning);
        addRecoveryKeys(dataFolder.toPath(), plugin.getLogger()::info, plugin.getLogger()::warning);
        upgradeGuideMode(plugin, dataFolder.toPath());
        if (plugin.getConfig().contains("modules", true)) {
            plugin.getConfig().set("modules", null);
            plugin.saveConfig();
            ConsoleLog.info(plugin, TranslationKey.CONSOLE_MIGRATE_TOGGLES_MOVED);
        }
    }

    /**
     * An older bulk "Enable All" switched the MOTD on with its shipped text. If the module is on and its
     * lines are still the shipped default, nobody chose it, so turn it off once (backup first).
     */
    static void disableUntouchedMotd(JavaPlugin plugin, Path file) {
        String marker = "p12_motd_checked";
        if (plugin.getConfig().getBoolean(marker, false) || !Files.exists(file)) {
            return;
        }
        plugin.getConfig().set(marker, true);
        plugin.saveConfig();
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file.toFile());
        if (!cfg.getBoolean("enabled", false) || !cfg.getString("line-1", "").contains("Zelly's Nexus</bold></gold> <dark_gray>| <yellow>Survival Server")) {
            return;
        }
        try {
            Path backups = plugin.getDataFolder().toPath().resolve("backups");
            Files.createDirectories(backups);
            Files.copy(file, backups.resolve("motd-config-" + System.currentTimeMillis() + ".yml"));
            cfg.set("enabled", false);
            cfg.save(file.toFile());
            ConsoleLog.info(plugin, TranslationKey.CONSOLE_MIGRATE_MOTD_OFF);
        } catch (IOException e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_MIGRATE_MOTD_FAILED, e.getMessage());
        }
    }

    static void exportLang(JavaPlugin plugin, Path langDir) {
        dev.zellys.nexus.common.translation.Translator.setOverrideDirectory(langDir);
        try {
            Files.createDirectories(langDir);
            for (String language : new String[] {"en", "es"}) {
                String resource = "lang/translations_" + language + ".yml";
                if (!Files.exists(langDir.resolve("translations_" + language + ".yml")) && plugin.getResource(resource) != null) {
                    try (java.io.InputStream in = plugin.getResource(resource)) {
                        Files.copy(in, langDir.resolve("translations_" + language + ".yml"));
                    }
                }
            }
        } catch (IOException e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_MIGRATE_LANG_EXPORT_FAILED, langDir, e.getMessage());
        }
    }

    /** The chat prefix is uppercase now. config.yml is backed up first. Returns true when the file changed. */
    static boolean uppercasePrefix(Path dataFolder, Consumer<String> info, Consumer<String> warn) {
        Path file = dataFolder.resolve("config.yml");
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file.toFile());
        String prefix = yaml.getString("theme.prefix");
        if (prefix == null || !prefix.contains("[Zn]")) {
            return false;
        }
        try {
            backup(dataFolder, file, "config");
            yaml.set("theme.prefix", prefix.replace("[Zn]", "[ZN]"));
            yaml.save(file.toFile());
        } catch (IOException e) {
            warn.accept("Could not change the chat prefix to [ZN]: " + e.getMessage());
            return false;
        }
        info.accept("Changed the chat prefix to [ZN]; the previous config.yml is in backups/.");
        return true;
    }

    /**
     * The client mod settings used another top-level name in older versions. A section that holds a
     * {@code profile} text and a {@code features} section, and is not {@code clientmod}, is moved to
     * {@code clientmod} (any profile other than {@code consumer} becomes {@code clientmod}). config.yml is
     * backed up first. Returns true when the file changed.
     */
    static boolean renameClientModSection(Path dataFolder, Consumer<String> info, Consumer<String> warn) {
        Path file = dataFolder.resolve("config.yml");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file.toFile());
        if (yaml.isConfigurationSection("clientmod")) {
            return false;
        }
        String oldKey = null;
        for (String key : yaml.getKeys(false)) {
            ConfigurationSection section = yaml.getConfigurationSection(key);
            if (section != null && section.isString("profile") && section.isConfigurationSection("features")) {
                oldKey = key;
                break;
            }
        }
        if (oldKey == null) {
            return false;
        }
        ConfigurationSection old = yaml.getConfigurationSection(oldKey);
        try {
            backup(dataFolder, file, "config");
            String profile = "consumer".equalsIgnoreCase(old.getString("profile")) ? "consumer" : "clientmod";
            ConfigurationSection features = old.getConfigurationSection("features");
            yaml.set("clientmod.profile", profile);
            for (String feature : features.getKeys(false)) {
                yaml.set("clientmod.features." + feature, features.get(feature));
            }
            yaml.set(oldKey, null);
            yaml.save(file.toFile());
        } catch (IOException e) {
            warn.accept("Could not move the client mod settings to clientmod: " + e.getMessage());
            return false;
        }
        info.accept("Moved the client mod settings to config.yml > clientmod; the previous config.yml is in backups/.");
        return true;
    }

    private static final String OLD_KICK_DEFAULT =
            "<red>Server is stopping or restarting.<newline><gray>Please rejoin shortly.";

    /**
     * The screen settings of the ban and servercontrol modules move into config.yml > screens.
     * Both module files are backed up first. Returns true when the root config changed.
     */
    static boolean migrateScreens(Path dataFolder, FileConfiguration root, Consumer<String> info, Consumer<String> warn) {
        Path banFile = ModuleLayout.moduleDir(dataFolder, "ban").resolve("config.yml");
        Path controlFile = ModuleLayout.moduleDir(dataFolder, "servercontrol").resolve("config.yml");
        YamlConfiguration ban = YamlConfiguration.loadConfiguration(banFile.toFile());
        YamlConfiguration control = YamlConfiguration.loadConfiguration(controlFile.toFile());
        String[][] moves = {
                {"screens", "screens.enabled"},
                {"date-format", "screens.date-format"},
                {"help-url", "screens.links.help-url"},
                {"appeal-url", "screens.links.appeal-url"},
                {"store-url", "screens.links.store-url"},
        };
        boolean oldBan = java.util.Arrays.stream(moves).anyMatch(move -> ban.contains(move[0], true));
        boolean oldControl = control.contains("kick-message", true);
        if (!oldBan && !oldControl) {
            return false;
        }
        try {
            if (oldBan) {
                backup(dataFolder, banFile, "ban-config");
                for (String[] move : moves) {
                    if (ban.contains(move[0], true)) {
                        root.set(move[1], ban.get(move[0]));
                        ban.set(move[0], null);
                    }
                }
                ban.save(banFile.toFile());
            }
            if (oldControl) {
                backup(dataFolder, controlFile, "servercontrol-config");
                String kick = control.getString("kick-message", "");
                if (!kick.isBlank() && !kick.equals(OLD_KICK_DEFAULT)) {
                    root.set("screens.templates.stop", kick);
                    root.set("screens.templates.restart", kick);
                }
                control.set("kick-message", null);
                control.save(controlFile.toFile());
            }
        } catch (IOException e) {
            warn.accept("Could not move the disconnect screen settings: " + e.getMessage());
            return false;
        }
        info.accept("Moved the disconnect screen settings into config.yml > screens (backups in backups/).");
        return true;
    }

    /** Older ban records get the short appeal id, after a backup of the audit file. */
    static void backfillBanIds(Path dataFolder, Consumer<String> info, Consumer<String> warn) {
        Path file = ModulePaths.resolveDataFile(dataFolder, "ban", "ban-audit.yml");
        if (!Files.exists(file)) {
            return;
        }
        dev.zellys.nexus.ban.BanAudit audit = new dev.zellys.nexus.ban.BanAudit(file);
        if (!audit.needsIds()) {
            return;
        }
        try {
            backup(dataFolder, file, "ban-audit");
        } catch (IOException e) {
            warn.accept("Ban ids not added, the backup of the ban audit failed: " + e.getMessage());
            return;
        }
        info.accept("Added ban ids to " + audit.backfillIds() + " older ban records.");
    }

    /** Settings and stored values of removed features, per file. A file that has any is backed up first. */
    static void removeRetired(Path dataFolder, Consumer<String> info, Consumer<String> warn) {
        Path auth = ModuleLayout.moduleDir(dataFolder, "auth").resolve("config.yml");
        YamlConfiguration config = YamlConfiguration.loadConfiguration(auth.toFile());
        List<String> found = java.util.stream.Stream.of("otp-expiry-seconds", "email")
                .filter(key -> config.contains(key, true)).toList();
        if (!found.isEmpty()) {
            try {
                backup(dataFolder, auth, "auth-config");
                found.forEach(key -> config.set(key, null));
                config.save(auth.toFile());
                info.accept("Removed the settings of removed auth features (" + String.join(", ", found) + "); backup in backups/.");
            } catch (IOException e) {
                warn.accept("Could not remove the old auth settings: " + e.getMessage());
            }
        }
        removeRetiredClanData(dataFolder, info, warn);
        upgradeClanTag(dataFolder, "clans", "naming.max-tag-length", 6, 0, info, warn);
        upgradeClanTag(dataFolder, "tab", "tablist.clan-tag-format", OLD_CLAN_TAG, NEW_CLAN_TAG, info, warn);
        upgradeClanTag(dataFolder, "chat", "formatting.clan-tag-format", OLD_CLAN_TAG, NEW_CLAN_TAG, info, warn);
        upgradeChatFormats(dataFolder, info, warn);
    }

    /** An auth config written before the recovery options existed gets them, after a timestamped backup. */
    static void addRecoveryKeys(Path dataFolder, Consumer<String> info, Consumer<String> warn) {
        Path auth = ModuleLayout.moduleDir(dataFolder, "auth").resolve("config.yml");
        if (!Files.exists(auth)) {
            return;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(auth.toFile());
        List<String> missing = dev.zellys.nexus.auth.RecoverySettings.DEFAULTS.keySet().stream()
                .filter(key -> !config.contains(key, true)).toList();
        if (missing.isEmpty()) {
            return;
        }
        try {
            backup(dataFolder, auth, "auth-config");
            missing.forEach(key -> config.set(key, dev.zellys.nexus.auth.RecoverySettings.DEFAULTS.get(key)));
            config.save(auth.toFile());
            info.accept("Added the account recovery and PIN settings to the auth config; backup in backups/.");
        } catch (IOException e) {
            warn.accept("Could not add the account recovery settings: " + e.getMessage());
        }
    }

    /**
     * The guide used to default to chat pages. A config that still says "chat" and has no {@code guide.wiki_buttons}
     * (written before the dialog guide) moves to the dialog guide once, after a backup; a later "chat" choice stays.
     */
    static void upgradeGuideMode(JavaPlugin plugin, Path dataFolder) {
        var config = plugin.getConfig();
        if (config.contains("guide.wiki_buttons", true)) {
            return;
        }
        try {
            if ("chat".equalsIgnoreCase(config.getString("guide.mode", ""))) {
                backup(dataFolder, dataFolder.resolve("config.yml"), "config");
                config.set("guide.mode", "dialog");
                ConsoleLog.info(plugin, TranslationKey.CONSOLE_MIGRATE_GUIDE_DIALOGS);
            }
            config.set("guide.wiki_buttons", true);
            plugin.saveConfig();
        } catch (IOException e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_MIGRATE_GUIDE_FAILED, e.getMessage());
        }
    }

    private static final String CH = "<channel><tag><prefix>";
    private static final String CL = "<suffix><gray>: <white><message>";
    /** Chat templates as shipped before the clan tag format (key suffix to old text and new text). */
    private static final java.util.Map<String, String[]> OLD_CHAT_FORMATS = java.util.Map.ofEntries(
            java.util.Map.entry("formatting.local-format", new String[] {"<gray>[L] <prefix><player><suffix><gray>: <white><message>", "<channel><tag><prefix><player>" + CL}),
            java.util.Map.entry("formatting.global-format", new String[] {"<gold>[G] <prefix><player><suffix><gray>: <white><message>", "<channel><tag><prefix><player>" + CL}),
            java.util.Map.entry("formatting.groups.admin.local-format", new String[] {"<red>[L-Admin] <prefix><player><suffix><dark_gray> » <white><message>", CH + "<red><player></red>" + CL}),
            java.util.Map.entry("formatting.groups.admin.global-format", new String[] {"<dark_red>[G-Admin] <prefix><player><suffix><dark_gray> » <white><message>", CH + "<red><player></red>" + CL}),
            java.util.Map.entry("formatting.groups.mod.local-format", new String[] {"<dark_purple>[L-Mod] <prefix><player><suffix><dark_gray> » <white><message>", CH + "<light_purple><player></light_purple>" + CL}),
            java.util.Map.entry("formatting.groups.mod.global-format", new String[] {"<light_purple>[G-Mod] <prefix><player><suffix><dark_gray> » <white><message>", CH + "<light_purple><player></light_purple>" + CL}),
            java.util.Map.entry("formatting.groups.vip.local-format", new String[] {"<gold>[L-VIP] <prefix><player><suffix><gray> » <white><message>", CH + "<gold><player></gold>" + CL}),
            java.util.Map.entry("formatting.groups.vip.global-format", new String[] {"<yellow>[G-VIP] <prefix><player><suffix><gray> » <white><message>", CH + "<gold><player></gold>" + CL}));

    /**
     * Rewrites the chat templates that still equal the old shipped text (hard-coded [G-Admin] style markers) to the
     * clan-tag templates, after one backup. A template an admin edited is never touched.
     */
    static void upgradeChatFormats(Path dataFolder, Consumer<String> info, Consumer<String> warn) {
        Path file = ModuleLayout.moduleDir(dataFolder, "chat").resolve("config.yml");
        if (!Files.exists(file)) {
            return;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file.toFile());
        List<String> changed = OLD_CHAT_FORMATS.entrySet().stream()
                .filter(e -> e.getValue()[0].equals(config.getString(e.getKey()))).map(java.util.Map.Entry::getKey).sorted().toList();
        if (changed.isEmpty()) {
            return;
        }
        try {
            backup(dataFolder, file, "chat-config");
            changed.forEach(key -> config.set(key, OLD_CHAT_FORMATS.get(key)[1]));
            config.save(file.toFile());
            info.accept("Updated " + changed.size() + " chat format(s) to the clan-tag layout; backup in backups/.");
        } catch (IOException e) {
            warn.accept("Could not update the chat formats: " + e.getMessage());
        }
    }

    private static final String OLD_CLAN_TAG = "<gold>[<clan>] </gold>";
    private static final String NEW_CLAN_TAG = "<clan_color>[<clan>] </clan_color>";

    /**
     * Replaces a clan tag setting still at its old default (whole name in TAB, per-clan colour), once, after a
     * backup. The new {@code naming.default-color} marks an already upgraded clans file, so a later choice stays.
     */
    private static void upgradeClanTag(Path dataFolder, String module, String key, Object old, Object value,
                                       Consumer<String> info, Consumer<String> warn) {
        Path file = ModuleLayout.moduleDir(dataFolder, module).resolve("config.yml");
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file.toFile());
        boolean upgraded = module.equals("clans") && config.contains("naming.default-color", true);
        if (upgraded || !old.equals(config.get(key))) {
            return;
        }
        try {
            backup(dataFolder, file, module + "-config");
            config.set(key, value);
            if (module.equals("clans")) {
                config.set("naming.default-color", "gold");
            }
            config.save(file.toFile());
            info.accept("Updated " + module + " " + key + " to " + value + "; backup in backups/.");
        } catch (IOException e) {
            warn.accept("Could not update " + module + " " + key + ": " + e.getMessage());
        }
    }

    private static void removeRetiredClanData(Path dataFolder, Consumer<String> info, Consumer<String> warn) {
        Path file = ModulePaths.resolveDataFile(dataFolder, "clans", "clans.yml");
        dev.zellys.nexus.common.store.YamlStore store = new dev.zellys.nexus.common.store.YamlStore(file);
        try {
            java.util.Map<String, Object> root = store.load();
            if (!(root.get("clans") instanceof java.util.Map<?, ?> clans)) {
                return;
            }
            List<String> retired = List.of("banner", "locale", "warsWon", "wars", "trusted");
            boolean any = clans.values().stream().anyMatch(clan -> clan instanceof java.util.Map<?, ?> map
                    && retired.stream().anyMatch(map::containsKey));
            if (!any) {
                return;
            }
            backup(dataFolder, file, "clans-data");
            for (Object clan : clans.values()) {
                if (clan instanceof java.util.Map<?, ?> map) {
                    map.keySet().removeIf(retired::contains);
                }
            }
            store.save(root);
            info.accept("Removed the stored clan wars, trust list, banner and locale; backup in backups/.");
        } catch (IOException | RuntimeException e) {
            warn.accept("Could not clean the old clan data: " + e.getMessage());
        }
    }

    private static void backup(Path dataFolder, Path file, String name) throws IOException {
        Path backups = dataFolder.resolve("backups");
        Files.createDirectories(backups);
        Files.copy(file, backups.resolve(name + "-" + System.currentTimeMillis() + ".yml"));
    }

    static void migrateModuleConfigs(JavaPlugin plugin, File modulesDir) {
        for (String module : MODULE_TEMPLATES) {
            File moduleSubdir = ModuleLayout.moduleDir(plugin.getDataFolder(), module);
            try {
                Files.createDirectories(moduleSubdir.toPath());
            } catch (IOException e) {
                ConsoleLog.warning(plugin, TranslationKey.CONSOLE_MIGRATE_MODULE_DIR, moduleSubdir, e.getMessage());
                continue;
            }

            File legacyFile = new File(modulesDir, module + ".yml");
            File targetConfig = new File(moduleSubdir, "config.yml");

            if (legacyFile.exists()) {
                ModulePaths.migrateFile(legacyFile.toPath(), targetConfig.toPath());
            }
            boolean created = false;
            if (!targetConfig.exists()) {
                ModuleLayout.saveDefault(plugin, module);
                created = true;
            }
            YamlConfiguration moduleYaml = YamlConfiguration.loadConfiguration(targetConfig);
            boolean explicitEnabled = moduleYaml.contains("enabled", true);
            if (!explicitEnabled || created) {
                boolean enabled = plugin.getConfig().getBoolean("modules." + module + ".enabled", created);
                moduleYaml.set("enabled", enabled);
                try {
                    moduleYaml.save(targetConfig);
                } catch (IOException e) {
                    ConsoleLog.warning(plugin, TranslationKey.CONSOLE_MIGRATE_TOGGLE_FAILED, targetConfig, e.getMessage());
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
        List<String> removedKeys = new ArrayList<>();
        for (String legacyKey : REMOVED_LEGACY_KEYS) {
            if (config.contains(legacyKey, true)) {
                ConfigurationSection section = config.getConfigurationSection(legacyKey);
                if (section != null && !section.getKeys(true).isEmpty()) {
                    for (String sub : section.getKeys(true)) {
                        if (!section.isConfigurationSection(sub)) {
                            removedKeys.add(legacyKey + "." + sub);
                        }
                    }
                } else {
                    removedKeys.add(legacyKey);
                }
                config.set(legacyKey, null);
            }
        }
        if (!removedKeys.isEmpty() && warn != null) {
            warn.accept("Cleaned removed legacy config keys: " + String.join(", ", removedKeys));
        }
        if (!config.contains("bedrock_forms", true)) {
            config.set("bedrock_forms", true);
        }
        if (!config.contains("setup_notice", true)) {
            config.set("setup_notice", true);
        }
        if (!config.contains("setup_reminder_days", true)) {
            config.set("setup_reminder_days", 7);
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
