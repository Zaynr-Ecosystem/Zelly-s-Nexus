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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NexusConfigTest {

    @Test
    void testDefaults() {
        YamlConfiguration yaml = new YamlConfiguration();
        NexusConfig config = NexusConfig.load(yaml);

        assertEquals("en", config.language());
        assertTrue(config.dialogs());
        assertTrue(config.commands().registerRootAliases());
        assertTrue(config.commands().disabledRootAliases().isEmpty());
        assertTrue(config.commands().isRootAliasEnabled("spawn"));
        assertTrue(config.isModuleEnabled("auth"));
        assertTrue(config.isModuleEnabled("antibot"));
        assertTrue(config.isModuleEnabled("clans"));
        assertFalse(config.isModuleEnabled("debug"));

        assertEquals(12, config.auth().sessionHours());
        assertEquals(43200L, config.auth().sessionSeconds());
        assertEquals(3, config.auth().maxAccountsPerIp());
        assertEquals(4, config.auth().minPasswordLength());
        assertEquals(64, config.auth().maxPasswordLength());
        assertEquals(5, config.auth().maxFailedAttempts());
        assertEquals(60L, config.auth().lockoutSeconds());
        assertEquals(300L, config.auth().otpExpirySeconds());
        assertEquals(20L, config.auth().formDelayTicks());

        assertEquals(10L, config.antibot().windowSeconds());
        assertEquals(4, config.antibot().maxJoinsPerWindow());

        assertEquals(100, config.essentials().nearRadius());
        assertEquals(100, config.essentials().burnTicks());

        assertEquals(100, config.chat().localRadius());
        assertEquals(10000.0, config.chat().localRadiusSquared());

        assertEquals(120L, config.clans().inviteSeconds());
        assertEquals(32, config.clans().maxNameLength());

        assertEquals(8, config.itemedit().loreLines());

        assertEquals(-1000, config.essentials().rtpMin());
        assertEquals(1000, config.essentials().rtpMax());
        assertEquals(120L, config.essentials().tpaTimeoutSeconds());
        assertFalse(config.clans().friendlyFireDefault());
        assertEquals(200L, config.tab().bossbarDurationTicks());
        assertEquals(BossBar.Color.BLUE, config.tab().bossbarColor());
        assertEquals(BossBar.Overlay.PROGRESS, config.tab().bossbarOverlay());

        assertTrue(config.updater().checkOnBoot());
    }

    @Test
    void testClampingInvalidValues() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("auth.session-hours", -5);
        yaml.set("auth.max-accounts-per-ip", 0);
        yaml.set("auth.min-password-length", -1);
        yaml.set("auth.max-password-length", 2);
        yaml.set("auth.max-failed-attempts", -1);
        yaml.set("auth.lockout-seconds", 0);
        yaml.set("auth.otp-expiry-seconds", 5);
        yaml.set("auth.form-delay-ticks", -1);
        yaml.set("antibot.window-seconds", 0);
        yaml.set("antibot.max-joins-per-window", -2);
        yaml.set("essentials.near-radius", 0);
        yaml.set("essentials.burn-ticks", 0);
        yaml.set("essentials.tpa-timeout-seconds", 0);
        yaml.set("chat.local-radius", 0);
        yaml.set("clans.invite-seconds", 0);
        yaml.set("clans.max-name-length", 1);
        yaml.set("itemedit.lore-lines", 0);

        NexusConfig config = NexusConfig.load(yaml);

        assertEquals(1, config.auth().sessionHours());
        assertEquals(1, config.auth().maxAccountsPerIp());
        assertEquals(1, config.auth().minPasswordLength());
        assertEquals(2, config.auth().maxPasswordLength());
        assertEquals(1, config.auth().maxFailedAttempts());
        assertEquals(1L, config.auth().lockoutSeconds());
        assertEquals(10L, config.auth().otpExpirySeconds());
        assertEquals(0L, config.auth().formDelayTicks());
        assertEquals(1L, config.antibot().windowSeconds());
        assertEquals(1, config.antibot().maxJoinsPerWindow());
        assertEquals(1, config.essentials().nearRadius());
        assertEquals(1, config.essentials().burnTicks());
        assertEquals(1L, config.essentials().tpaTimeoutSeconds());
        assertEquals(1, config.chat().localRadius());
        assertEquals(1L, config.clans().inviteSeconds());
        assertEquals(3, config.clans().maxNameLength());
        assertEquals(1, config.itemedit().loreLines());
    }

    @Test
    void testModuleOverrides() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("modules.auth.enabled", false);
        yaml.set("modules.debug.enabled", true);

        NexusConfig config = NexusConfig.load(yaml);

        assertFalse(config.isModuleEnabled("auth"));
        assertTrue(config.isModuleEnabled("debug"));
        assertTrue(config.isModuleEnabled("chat"));
    }

    @Test
    void testCommandsSettings() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("commands.register-root-aliases", false);
        yaml.set("commands.disabled-root-aliases", List.of("spawn", "home"));

        NexusConfig config = NexusConfig.load(yaml);

        assertFalse(config.commands().registerRootAliases());
        assertEquals(Set.of("spawn", "home"), config.commands().disabledRootAliases());
        assertFalse(config.commands().isRootAliasEnabled("spawn"));
        assertFalse(config.commands().isRootAliasEnabled("home"));
        assertFalse(config.commands().isRootAliasEnabled("heal"));

        YamlConfiguration yaml2 = new YamlConfiguration();
        yaml2.set("commands.register-root-aliases", true);
        yaml2.set("commands.disabled-root-aliases", List.of("spawn"));

        NexusConfig config2 = NexusConfig.load(yaml2);

        assertTrue(config2.commands().registerRootAliases());
        assertFalse(config2.commands().isRootAliasEnabled("SPAWN"));
        assertTrue(config2.commands().isRootAliasEnabled("home"));
    }

    @Test
    void testLoadingFromModulesDirectory(@TempDir Path tempDir) throws IOException {
        Path modulesDir = Files.createDirectories(tempDir.resolve("modules"));

        Files.writeString(modulesDir.resolve("auth.yml"), """
                session-hours: 24
                max-accounts-per-ip: 5
                min-password-length: 8
                max-password-length: 128
                max-failed-attempts: 10
                lockout-seconds: 120
                otp-expiry-seconds: 600
                form-delay-ticks: 40
                mojang:
                  timeout-seconds: 8
                  cache-seconds: 7200
                """);

        Files.writeString(modulesDir.resolve("antibot.yml"), """
                window-seconds: 25
                max-joins-per-window: 8
                """);

        Files.writeString(modulesDir.resolve("essentials.yml"), """
                near-radius: 150
                burn-ticks: 200
                rtp-min: -500
                rtp-max: 2500
                tpa-timeout-seconds: 45
                """);

        Files.writeString(modulesDir.resolve("chat.yml"), """
                local-radius: 250
                """);

        Files.writeString(modulesDir.resolve("clans.yml"), """
                invite-seconds: 300
                max-name-length: 16
                friendly-fire-default: true
                """);

        Files.writeString(modulesDir.resolve("itemedit.yml"), """
                lore-lines: 16
                """);

        Files.writeString(modulesDir.resolve("tab.yml"), """
                bossbar:
                  duration-ticks: 100
                  color: red
                  overlay: NOTCHED_10
                """);

        YamlConfiguration rootConfig = new YamlConfiguration();
        rootConfig.set("config-version", 2);
        rootConfig.set("language", "es");
        rootConfig.set("dialogs", false);

        NexusConfig config = NexusConfig.load(tempDir.toFile(), rootConfig);

        assertEquals(2, config.configVersion());
        assertEquals("es", config.language());
        assertFalse(config.dialogs());

        assertEquals(24, config.auth().sessionHours());
        assertEquals(86400L, config.auth().sessionSeconds());
        assertEquals(5, config.auth().maxAccountsPerIp());
        assertEquals(8, config.auth().minPasswordLength());
        assertEquals(128, config.auth().maxPasswordLength());
        assertEquals(10, config.auth().maxFailedAttempts());
        assertEquals(120L, config.auth().lockoutSeconds());
        assertEquals(600L, config.auth().otpExpirySeconds());
        assertEquals(40L, config.auth().formDelayTicks());
        assertEquals(Duration.ofSeconds(8), config.auth().mojang().timeout());
        assertEquals(7200L, config.auth().mojang().cacheTtlSeconds());

        assertEquals(25L, config.antibot().windowSeconds());
        assertEquals(8, config.antibot().maxJoinsPerWindow());

        assertEquals(150, config.essentials().nearRadius());
        assertEquals(200, config.essentials().burnTicks());

        assertEquals(250, config.chat().localRadius());
        assertEquals(62500.0, config.chat().localRadiusSquared());

        assertEquals(300L, config.clans().inviteSeconds());
        assertEquals(16, config.clans().maxNameLength());

        assertEquals(16, config.itemedit().loreLines());

        assertEquals(-500, config.essentials().rtpMin());
        assertEquals(2500, config.essentials().rtpMax());
        assertEquals(45L, config.essentials().tpaTimeoutSeconds());
        assertTrue(config.clans().friendlyFireDefault());
        assertEquals(100L, config.tab().bossbarDurationTicks());
        assertEquals(BossBar.Color.RED, config.tab().bossbarColor());
        assertEquals(BossBar.Overlay.NOTCHED_10, config.tab().bossbarOverlay());
    }

    @Test
    void testInvertedRtpBoundsAreSwapped() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("essentials.rtp-min", 3000);
        yaml.set("essentials.rtp-max", -200);

        NexusConfig config = NexusConfig.load(yaml);

        assertEquals(-200, config.essentials().rtpMin());
        assertEquals(3000, config.essentials().rtpMax());
    }

    @Test
    void testInvalidTabEnumFallsBackToDefaults() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("tab.bossbar.color", "nope");
        yaml.set("tab.bossbar.duration-ticks", 0);

        NexusConfig config = NexusConfig.load(yaml);

        assertEquals(BossBar.Color.BLUE, config.tab().bossbarColor());
        assertEquals(1L, config.tab().bossbarDurationTicks());
    }

    @Test
    void testModulesDirectoryFallbackToRoot(@TempDir Path tempDir) throws IOException {
        Path modulesDir = Files.createDirectories(tempDir.resolve("modules"));
        Files.writeString(modulesDir.resolve("auth.yml"), """
                session-hours: 18
                """);

        YamlConfiguration rootConfig = new YamlConfiguration();
        rootConfig.set("chat.local-radius", 180);

        NexusConfig config = NexusConfig.load(tempDir.toFile(), rootConfig);

        assertEquals(18, config.auth().sessionHours());
        assertEquals(180, config.chat().localRadius());
    }
}
