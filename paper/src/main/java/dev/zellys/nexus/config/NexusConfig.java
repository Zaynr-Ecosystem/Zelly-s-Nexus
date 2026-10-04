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
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public record NexusConfig(
        int configVersion,
        String language,
        boolean dialogs,
        CommandsSettings commands,
        Map<String, Boolean> modules,
        AuthSettings auth,
        AntibotSettings antibot,
        EssentialsSettings essentials,
        ChatSettings chat,
        ClanSettings clans,
        ItemEditSettings itemedit,
        TabSettings tab,
        UpdaterSettings updater
) {
    public boolean isModuleEnabled(String name) {
        if ("debug".equalsIgnoreCase(name)) {
            return modules.getOrDefault("debug", false);
        }
        return modules.getOrDefault(name.toLowerCase(), true);
    }

    public record CommandsSettings(
            boolean registerRootAliases,
            Set<String> disabledRootAliases
    ) {
        public boolean isRootAliasEnabled(String command) {
            if (!registerRootAliases) {
                return false;
            }
            return command != null && !disabledRootAliases.contains(command.toLowerCase());
        }

        public <V> Map<String, V> enabled(Map<String, V> aliases) {
            Map<String, V> enabled = new LinkedHashMap<>();
            aliases.forEach((name, value) -> {
                if (isRootAliasEnabled(name)) {
                    enabled.put(name, value);
                }
            });
            return enabled;
        }
    }

    public record AuthSettings(
            int sessionHours,
            int maxAccountsPerIp,
            int minPasswordLength,
            int maxPasswordLength,
            int maxFailedAttempts,
            long lockoutSeconds,
            long otpExpirySeconds,
            long formDelayTicks,
            MojangSettings mojang
    ) {
        public long sessionSeconds() {
            return (long) sessionHours * 3600L;
        }
    }

    public record MojangSettings(
            Duration timeout,
            long cacheTtlSeconds
    ) {}

    public record AntibotSettings(
            long windowSeconds,
            int maxJoinsPerWindow
    ) {}

    public record EssentialsSettings(
            int nearRadius,
            int burnTicks,
            int rtpMin,
            int rtpMax,
            long tpaTimeoutSeconds
    ) {}

    public record ChatSettings(
            int localRadius
    ) {
        public double localRadiusSquared() {
            return (double) localRadius * (double) localRadius;
        }
    }

    public record ClanSettings(
            long inviteSeconds,
            int maxNameLength,
            boolean friendlyFireDefault
    ) {
        public static final int DEFAULT_MAX_NAME_LENGTH = 32;
    }

    public record ItemEditSettings(
            int loreLines
    ) {
        public static final int DEFAULT_LORE_LINES = 8;
    }

    public record TabSettings(
            long bossbarDurationTicks,
            BossBar.Color bossbarColor,
            BossBar.Overlay bossbarOverlay
    ) {}

    public record UpdaterSettings(
            boolean checkOnBoot
    ) {}

    public static NexusConfig load(JavaPlugin plugin) {
        return load(plugin.getDataFolder(), plugin.getConfig());
    }

    public static NexusConfig load(FileConfiguration rootConfig) {
        return load(null, rootConfig);
    }

    public static NexusConfig load(File dataFolder, FileConfiguration rootConfig) {
        int configVersion = rootConfig != null ? rootConfig.getInt("config-version", 1) : 1;
        String language = rootConfig != null ? rootConfig.getString("language", "en") : "en";
        boolean dialogs = rootConfig == null || rootConfig.getBoolean("dialogs", true);

        boolean registerAliases = rootConfig == null || rootConfig.getBoolean("commands.register-root-aliases", true);
        List<String> disabledList = rootConfig != null ? rootConfig.getStringList("commands.disabled-root-aliases") : List.of();
        Set<String> disabledSet = new HashSet<>();
        for (String alias : disabledList) {
            if (alias != null && !alias.isBlank()) {
                disabledSet.add(alias.trim().toLowerCase());
            }
        }
        CommandsSettings commands = new CommandsSettings(registerAliases, Collections.unmodifiableSet(disabledSet));

        Map<String, Boolean> modules = new HashMap<>();
        if (rootConfig != null) {
            ConfigurationSection section = rootConfig.getConfigurationSection("modules");
            if (section != null) {
                for (String key : section.getKeys(false)) {
                    modules.put(key.toLowerCase(), rootConfig.getBoolean("modules." + key + ".enabled", true));
                }
            }
        }

        ConfigurationSection authSec = resolveModuleSection(dataFolder, rootConfig, "auth");
        int sessionHours = Math.max(1, getInt(authSec, rootConfig, "auth", "session-hours", 12));
        int maxAccounts = Math.max(1, getInt(authSec, rootConfig, "auth", "max-accounts-per-ip", 3));
        int minPass = Math.max(1, getInt(authSec, rootConfig, "auth", "min-password-length", 4));
        int maxPass = Math.max(minPass, getInt(authSec, rootConfig, "auth", "max-password-length", 64));
        int maxFailed = Math.max(1, getInt(authSec, rootConfig, "auth", "max-failed-attempts", 5));
        long lockout = Math.max(1L, getLong(authSec, rootConfig, "auth", "lockout-seconds", 60L));
        long otpExp = Math.max(10L, getLong(authSec, rootConfig, "auth", "otp-expiry-seconds", 300L));
        long formDelay = Math.max(0L, getLong(authSec, rootConfig, "auth", "form-delay-ticks", 20L));
        int mojangTimeout = Math.max(1, getInt(authSec, rootConfig, "auth", "mojang.timeout-seconds", 4));
        long mojangCache = Math.max(60L, getLong(authSec, rootConfig, "auth", "mojang.cache-seconds", 3600L));

        AuthSettings auth = new AuthSettings(
                sessionHours,
                maxAccounts,
                minPass,
                maxPass,
                maxFailed,
                lockout,
                otpExp,
                formDelay,
                new MojangSettings(Duration.ofSeconds(mojangTimeout), mojangCache)
        );

        ConfigurationSection antibotSec = resolveModuleSection(dataFolder, rootConfig, "antibot");
        long windowSec = Math.max(1L, getLong(antibotSec, rootConfig, "antibot", "window-seconds", 10L));
        int maxJoins = Math.max(1, getInt(antibotSec, rootConfig, "antibot", "max-joins-per-window", 4));
        AntibotSettings antibot = new AntibotSettings(windowSec, maxJoins);

        ConfigurationSection essentialsSec = resolveModuleSection(dataFolder, rootConfig, "essentials");
        int nearRad = Math.max(1, getInt(essentialsSec, rootConfig, "essentials", "near-radius", 100));
        int burnTicks = Math.max(1, getInt(essentialsSec, rootConfig, "essentials", "burn-ticks", 100));
        int rtpMin = getInt(essentialsSec, rootConfig, "essentials", "rtp-min", -1000);
        int rtpMax = getInt(essentialsSec, rootConfig, "essentials", "rtp-max", 1000);
        long tpaTimeout = Math.max(1L, getLong(essentialsSec, rootConfig, "essentials", "tpa-timeout-seconds", 120L));
        EssentialsSettings essentials = new EssentialsSettings(
                nearRad,
                burnTicks,
                Math.min(rtpMin, rtpMax),
                Math.max(rtpMin, rtpMax),
                tpaTimeout
        );

        ConfigurationSection chatSec = resolveModuleSection(dataFolder, rootConfig, "chat");
        int chatRad = Math.max(1, getInt(chatSec, rootConfig, "chat", "local-radius", 100));
        ChatSettings chat = new ChatSettings(chatRad);

        ConfigurationSection clansSec = resolveModuleSection(dataFolder, rootConfig, "clans");
        long inviteSec = Math.max(1L, getLong(clansSec, rootConfig, "clans", "invite-seconds", 120L));
        int maxClanName = Math.max(3, getInt(clansSec, rootConfig, "clans", "max-name-length", ClanSettings.DEFAULT_MAX_NAME_LENGTH));
        ClanSettings clans = new ClanSettings(
                inviteSec,
                maxClanName,
                getBoolean(clansSec, rootConfig, "clans", "friendly-fire-default", false)
        );

        ConfigurationSection itemeditSec = resolveModuleSection(dataFolder, rootConfig, "itemedit");
        int loreLines = Math.max(1, getInt(itemeditSec, rootConfig, "itemedit", "lore-lines", ItemEditSettings.DEFAULT_LORE_LINES));
        ItemEditSettings itemedit = new ItemEditSettings(loreLines);

        ConfigurationSection tabSec = resolveModuleSection(dataFolder, rootConfig, "tab");
        TabSettings tab = new TabSettings(
                Math.max(1L, getLong(tabSec, rootConfig, "tab", "bossbar.duration-ticks", 200L)),
                getEnum(tabSec, rootConfig, "tab", "bossbar.color", BossBar.Color.BLUE),
                getEnum(tabSec, rootConfig, "tab", "bossbar.overlay", BossBar.Overlay.PROGRESS)
        );

        boolean checkBoot = rootConfig == null || rootConfig.getBoolean("updater.check-on-boot", true);
        UpdaterSettings updater = new UpdaterSettings(checkBoot);

        return new NexusConfig(
                configVersion,
                language,
                dialogs,
                commands,
                modules,
                auth,
                antibot,
                essentials,
                chat,
                clans,
                itemedit,
                tab,
                updater
        );
    }

    private static ConfigurationSection resolveModuleSection(File dataFolder, FileConfiguration rootConfig, String moduleName) {
        if (dataFolder != null) {
            File moduleFile = new File(new File(dataFolder, "modules"), moduleName + ".yml");
            if (moduleFile.exists()) {
                YamlConfiguration moduleYaml = YamlConfiguration.loadConfiguration(moduleFile);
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

    private static int getInt(ConfigurationSection sec, FileConfiguration root, String prefix, String path, int def) {
        if (sec != null && sec.contains(path)) {
            return sec.getInt(path, def);
        }
        if (root != null && root.contains(prefix + "." + path)) {
            return root.getInt(prefix + "." + path, def);
        }
        return def;
    }

    private static long getLong(ConfigurationSection sec, FileConfiguration root, String prefix, String path, long def) {
        if (sec != null && sec.contains(path)) {
            return sec.getLong(path, def);
        }
        if (root != null && root.contains(prefix + "." + path)) {
            return root.getLong(prefix + "." + path, def);
        }
        return def;
    }

    private static boolean getBoolean(ConfigurationSection sec, FileConfiguration root, String prefix, String path, boolean def) {
        if (sec != null && sec.contains(path)) {
            return sec.getBoolean(path, def);
        }
        if (root != null && root.contains(prefix + "." + path)) {
            return root.getBoolean(prefix + "." + path, def);
        }
        return def;
    }

    private static <E extends Enum<E>> E getEnum(ConfigurationSection sec, FileConfiguration root, String prefix, String path, E def) {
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
}
