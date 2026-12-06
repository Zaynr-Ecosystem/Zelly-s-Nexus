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
import java.time.Duration;
import java.util.List;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import dev.zellys.nexus.config.NexusConfig.*;
import static dev.zellys.nexus.config.ConfigReads.*;

/** Reads the auth, antibot, toolkit, ban, updater, auto-reload and client-mod sections of the Nexus config. */
final class AccessConfigSections {
    private AccessConfigSections() {
    }

    static AuthSettings auth(File dataFolder, FileConfiguration rootConfig) {
        ConfigurationSection authSec = resolveModuleSection(dataFolder, rootConfig, "auth");
        int sessionHours = Math.max(1, getInt(authSec, rootConfig, "auth", "session-hours", 12));
        int maxAccounts = Math.max(1, getInt(authSec, rootConfig, "auth", "max-accounts-per-ip", 3));
        int minPass = Math.min(72, Math.max(1, getInt(authSec, rootConfig, "auth", "min-password-length", 8)));
        int maxPass = Math.min(72, Math.max(minPass, getInt(authSec, rootConfig, "auth", "max-password-length", 64)));
        int maxFailed = Math.max(1, getInt(authSec, rootConfig, "auth", "max-failed-attempts", 5));
        long lockout = Math.max(1L, getLong(authSec, rootConfig, "auth", "lockout-seconds", 60L));
        long formDelay = Math.max(0L, getLong(authSec, rootConfig, "auth", "form-delay-ticks", 20L));
        int mojangTimeout = Math.max(1, getInt(authSec, rootConfig, "auth", "mojang.timeout-seconds", 4));
        long mojangCache = Math.max(60L, getLong(authSec, rootConfig, "auth", "mojang.cache-seconds", 3600L));
        long mojangNegativeCache = Math.max(1L, getLong(authSec, rootConfig, "auth", "mojang.negative-cache-seconds", 60L));

        boolean proxyTrust = getBoolean(authSec, rootConfig, "auth", "premium.proxy-trust", false);
        boolean directVerification = getBoolean(authSec, rootConfig, "auth", "premium.direct-verification", true);
        NameProtection nameProtection = NameProtection.from(
                getString(authSec, rootConfig, "auth", "premium.name-protection", "password"));
        boolean failClosed = getBoolean(authSec, rootConfig, "auth", "premium.fail-closed", true);
        PremiumSettings premium = new PremiumSettings(proxyTrust, directVerification, nameProtection, failClosed);

        boolean autoLoginBedrock = getBoolean(authSec, rootConfig, "auth", "auto-login-bedrock", true);
        boolean autoRegisterBedrock = getBoolean(authSec, rootConfig, "auth", "auto-register-bedrock", true);
        boolean autoLoginPremium = getBoolean(authSec, rootConfig, "auth", "auto-login-premium", true);
        boolean autoRegisterPremium = getBoolean(authSec, rootConfig, "auth", "auto-register-premium", true);
        boolean requirePasswordForStaff = getBoolean(authSec, rootConfig, "auth", "require-password-for-staff", true);
        boolean bedrockLinkedAccounts = getBoolean(authSec, rootConfig, "auth", "bedrock.linked-accounts", true);
        int loginTimeout = getInt(authSec, rootConfig, "auth", "login-timeout-seconds", 60);
        boolean applyBlindness = getBoolean(authSec, rootConfig, "auth", "security-effects.blindness", true);
        boolean applySlowness = getBoolean(authSec, rootConfig, "auth", "security-effects.slowness", true);
        boolean applyInvuln = getBoolean(authSec, rootConfig, "auth", "security-effects.invulnerability", true);
        boolean muteChatBeforeLogin = getBoolean(authSec, rootConfig, "auth", "security-effects.mute-chat", true);
        List<String> allowedCommands = authSec != null && authSec.contains("allowed-commands")
                ? authSec.getStringList("allowed-commands")
                : List.of("/zn auth", "/zn help");

        AuthSettings auth = new AuthSettings(
                sessionHours,
                maxAccounts,
                minPass,
                maxPass,
                maxFailed,
                lockout,
                formDelay,
                new MojangSettings(Duration.ofSeconds(mojangTimeout), mojangCache, mojangNegativeCache),
                premium,
                autoLoginBedrock,
                autoLoginPremium,
                autoRegisterBedrock,
                autoRegisterPremium,
                requirePasswordForStaff,
                bedrockLinkedAccounts,
                loginTimeout,
                applyBlindness,
                applySlowness,
                applyInvuln,
                muteChatBeforeLogin,
                allowedCommands,
                getBoolean(authSec, rootConfig, "auth", "isolated-world.enabled", true),
                getString(authSec, rootConfig, "auth", "isolated-world.name", "nexus_auth")
        );
        return auth;
    }

    static AntibotSettings antibot(File dataFolder, FileConfiguration rootConfig) {
        ConfigurationSection antibotSec = resolveModuleSection(dataFolder, rootConfig, "antibot");
        long windowSec = Math.max(1L, getLong(antibotSec, rootConfig, "antibot", "window-seconds", 10L));
        int maxJoins = Math.max(1, getInt(antibotSec, rootConfig, "antibot", "max-joins-per-window", 8));
        boolean attackAuto = getBoolean(antibotSec, rootConfig, "antibot", "attack-mode.auto-enable", true);
        int attackThresh = getInt(antibotSec, rootConfig, "antibot", "attack-mode.threshold", 8);
        int attackDur = getInt(antibotSec, rootConfig, "antibot", "attack-mode.duration-seconds", 60);
        boolean requirePing = getBoolean(antibotSec, rootConfig, "antibot", "checks.require-ping", false);
        boolean alertStaffAttack = getBoolean(antibotSec, rootConfig, "antibot", "checks.alert-staff", true);

        AntibotSettings antibot = new AntibotSettings(
                windowSec, maxJoins, attackAuto, attackThresh, attackDur, requirePing, alertStaffAttack
        );
        return antibot;
    }

    static ToolkitSettings toolkit(File dataFolder, FileConfiguration rootConfig) {
        ConfigurationSection toolkitSec = resolveModuleSection(dataFolder, rootConfig, "toolkit");
        int nearRad = Math.max(1, getInt(toolkitSec, rootConfig, "toolkit", "near-radius", 100));
        int burnTicks = Math.max(1, getInt(toolkitSec, rootConfig, "toolkit", "burn-ticks", 100));
        int rtpMin = hasKey(toolkitSec, rootConfig, "toolkit", "rtp.rtp-min")
                ? getInt(toolkitSec, rootConfig, "toolkit", "rtp.rtp-min", -1000)
                : getInt(toolkitSec, rootConfig, "toolkit", "rtp-min", -1000);
        int rtpMax = hasKey(toolkitSec, rootConfig, "toolkit", "rtp.rtp-max")
                ? getInt(toolkitSec, rootConfig, "toolkit", "rtp.rtp-max", 1000)
                : getInt(toolkitSec, rootConfig, "toolkit", "rtp-max", 1000);
        long tpaTimeout = Math.max(1L, getLong(toolkitSec, rootConfig, "toolkit", "tpa-timeout-seconds", 120L));
        int tpWarmup = getInt(toolkitSec, rootConfig, "toolkit", "teleport.warmup-seconds", 3);
        boolean tpCancelMove = getBoolean(toolkitSec, rootConfig, "toolkit", "teleport.cancel-on-move", true);
        boolean tpCancelDmg = getBoolean(toolkitSec, rootConfig, "toolkit", "teleport.cancel-on-damage", true);
        boolean spawnFirstJoin = getBoolean(toolkitSec, rootConfig, "toolkit", "spawn.on-first-join", true);
        boolean spawnDeath = getBoolean(toolkitSec, rootConfig, "toolkit", "spawn.on-death", false);
        int backCooldown = getInt(toolkitSec, rootConfig, "toolkit", "back.cooldown-seconds", 10);
        boolean backSaveDeath = getBoolean(toolkitSec, rootConfig, "toolkit", "back.save-on-death", true);
        boolean backOpenToAll = getBoolean(toolkitSec, rootConfig, "toolkit", "back.open-to-all", true);
        boolean safeLanding = getBoolean(toolkitSec, rootConfig, "toolkit", "teleport.safe-landing", true);
        int safeLandingRadius = getInt(toolkitSec, rootConfig, "toolkit", "teleport.safe-landing-radius", 3);
        int rtpCooldown = getInt(toolkitSec, rootConfig, "toolkit", "rtp.cooldown-seconds", 60);

        List<String> prankWorlds = List.of("*");
        if (toolkitSec != null && toolkitSec.contains("pranks.worlds")) {
            prankWorlds = List.copyOf(toolkitSec.getStringList("pranks.worlds"));
        } else if (rootConfig != null && rootConfig.contains("toolkit.pranks.worlds")) {
            prankWorlds = List.copyOf(rootConfig.getStringList("toolkit.pranks.worlds"));
        }

        ToolkitSettings toolkit = new ToolkitSettings(
                nearRad,
                burnTicks,
                Math.min(rtpMin, rtpMax),
                Math.max(rtpMin, rtpMax),
                tpaTimeout,
                tpWarmup,
                tpCancelMove,
                tpCancelDmg,
                spawnFirstJoin,
                spawnDeath,
                backCooldown,
                backSaveDeath,
                rtpCooldown,
                prankWorlds,
                backOpenToAll,
                safeLanding,
                safeLandingRadius
        );
        return toolkit;
    }

    static BanSettings ban(File dataFolder, FileConfiguration rootConfig) {
        ConfigurationSection banSec = resolveModuleSection(dataFolder, rootConfig, "ban");
        BanSettings ban = new BanSettings(
                banSec != null ? banSec.getString("server-name", "the server") : "the server",
                banSec != null ? banSec.getString("default-suspend-duration", "7d") : "7d"
        );
        return ban;
    }

    static UpdaterSettings updater(File dataFolder, FileConfiguration rootConfig) {
        ConfigurationSection updaterSec = resolveModuleSection(dataFolder, rootConfig, "updater");
        boolean checkBoot = getBoolean(updaterSec, rootConfig, "updater", "check-on-boot", true);
        String updaterRepo = updaterSec != null ? updaterSec.getString("repository", null) : null;
        if (updaterRepo == null && rootConfig != null) {
            updaterRepo = rootConfig.getString("updater.repository", null);
        }
        UpdaterSettings updater = new UpdaterSettings(checkBoot,
                updaterRepo == null || updaterRepo.isBlank() ? UpdaterSettings.DEFAULT_REPOSITORY : updaterRepo.trim());
        return updater;
    }

    static AutoReloadSettings autoReload(File dataFolder, FileConfiguration rootConfig) {
        ConfigurationSection autoSec = rootConfig != null ? rootConfig.getConfigurationSection("auto_reload") : null;
        boolean autoEnabled = autoSec == null || autoSec.getBoolean("enabled", true);
        int autoInterval = autoSec != null ? Math.max(1, autoSec.getInt("check_interval_seconds", 3)) : 3;
        boolean autoNotify = autoSec == null || autoSec.getBoolean("notify_admins", true);
        AutoReloadSettings autoReload = new AutoReloadSettings(autoEnabled, autoInterval, autoNotify);
        return autoReload;
    }

    static ClientModSettings clientmod(File dataFolder, FileConfiguration rootConfig) {
        ConfigurationSection hkSec = rootConfig != null ? rootConfig.getConfigurationSection("clientmod") : null;
        String hkProfile = hkSec != null ? hkSec.getString("profile", "consumer") : "consumer";
        ConfigurationSection hkFeatures = hkSec != null ? hkSec.getConfigurationSection("features") : null;
        ClientModSettings clientmod = new ClientModSettings(
                hkProfile,
                hkFeatures == null || hkFeatures.getBoolean("ui_menus", true),
                hkFeatures == null || hkFeatures.getBoolean("hub", true),
                hkFeatures == null || hkFeatures.getBoolean("auth_gate", true),
                hkFeatures == null || hkFeatures.getBoolean("animations", true),
                hkFeatures == null || hkFeatures.getBoolean("custom_title", true)
        );
        return clientmod;
    }
}
