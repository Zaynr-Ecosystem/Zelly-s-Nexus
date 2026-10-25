/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RecommendedServiceTest {

    @TempDir
    Path tempDir;

    private Plugin plugin;

    @BeforeEach
    void setup() throws Exception {
        plugin = (Plugin) Proxy.newProxyInstance(
                Plugin.class.getClassLoader(),
                new Class<?>[]{Plugin.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getDataFolder" -> tempDir.toFile();
                    case "getLogger" -> Logger.getLogger("NexusTest");
                    case "getName" -> "ZellysNexus";
                    default -> defaultValue(method.getReturnType());
                });

        YamlConfiguration root = new YamlConfiguration();
        root.set("language", "en");
        root.save(tempDir.resolve("config.yml").toFile());

        for (String mod : RecommendedService.RECOMMENDED_MODULES) {
            Path modDir = tempDir.resolve("modules").resolve(mod);
            Files.createDirectories(modDir);
            YamlConfiguration modConf = new YamlConfiguration();
            modConf.set("enabled", false);
            modConf.save(modDir.resolve("config.yml").toFile());
        }
    }

    @Test
    void testApplyAllApplyTwiceForceAndUndo() throws Exception {
        assertEquals(RecommendedService.Result.APPLIED, RecommendedService.apply(plugin, "all", false));

        YamlConfiguration root = YamlConfiguration.loadConfiguration(tempDir.resolve("config.yml").toFile());
        assertTrue(root.getBoolean(RecommendedService.marker(plugin, "config")));

        Path authFile = tempDir.resolve("modules/auth/config.yml");
        YamlConfiguration authConf = YamlConfiguration.loadConfiguration(authFile.toFile());
        assertTrue(authConf.getBoolean("enabled"));

        assertEquals(RecommendedService.Result.ALREADY, RecommendedService.apply(plugin, "all", false));

        assertEquals(RecommendedService.Result.APPLIED, RecommendedService.apply(plugin, "all", true));

        assertEquals(RecommendedService.Result.UNDONE, RecommendedService.undo(plugin, "all"));

        authConf = YamlConfiguration.loadConfiguration(authFile.toFile());
        assertFalse(authConf.getBoolean("enabled"));

        assertEquals(RecommendedService.Result.NOTHING_TO_UNDO, RecommendedService.undo(plugin, "all"));
    }

    @Test
    void testApplyAndUndoSingleModule() throws Exception {
        assertEquals(RecommendedService.Result.APPLIED, RecommendedService.apply(plugin, "auth", false));

        Path authFile = tempDir.resolve("modules/auth/config.yml");
        YamlConfiguration authConf = YamlConfiguration.loadConfiguration(authFile.toFile());
        assertTrue(authConf.getBoolean("enabled"));

        assertEquals(RecommendedService.Result.ALREADY, RecommendedService.apply(plugin, "auth", false));
        assertEquals(RecommendedService.Result.APPLIED, RecommendedService.apply(plugin, "auth", true));

        assertEquals(RecommendedService.Result.UNDONE, RecommendedService.undo(plugin, "auth"));
        authConf = YamlConfiguration.loadConfiguration(authFile.toFile());
        assertFalse(authConf.getBoolean("enabled"));

        assertEquals(RecommendedService.Result.NOTHING_TO_UNDO, RecommendedService.undo(plugin, "auth"));
    }

    @Test
    void testApplyAndUndoConfig() {
        assertEquals(RecommendedService.Result.APPLIED, RecommendedService.apply(plugin, "config", false));
        assertEquals(RecommendedService.Result.ALREADY, RecommendedService.apply(plugin, "config", false));
        assertEquals(RecommendedService.Result.APPLIED, RecommendedService.apply(plugin, "config", true));
        assertEquals(RecommendedService.Result.UNDONE, RecommendedService.undo(plugin, "config"));
        assertEquals(RecommendedService.Result.NOTHING_TO_UNDO, RecommendedService.undo(plugin, "config"));
    }

    @Test
    void testApplyAndUndoModules() throws Exception {
        assertEquals(RecommendedService.Result.APPLIED, RecommendedService.apply(plugin, "modules", false));

        for (String mod : RecommendedService.RECOMMENDED_MODULES) {
            Path modFile = tempDir.resolve("modules/" + mod + "/config.yml");
            assertTrue(YamlConfiguration.loadConfiguration(modFile.toFile()).getBoolean("enabled"), mod);
        }

        assertEquals(RecommendedService.Result.ALREADY, RecommendedService.apply(plugin, "modules", false));
        assertEquals(RecommendedService.Result.APPLIED, RecommendedService.apply(plugin, "modules", true));

        assertEquals(RecommendedService.Result.UNDONE, RecommendedService.undo(plugin, "modules"));

        for (String mod : RecommendedService.RECOMMENDED_MODULES) {
            Path modFile = tempDir.resolve("modules/" + mod + "/config.yml");
            assertFalse(YamlConfiguration.loadConfiguration(modFile.toFile()).getBoolean("enabled"), mod);
        }

        assertEquals(RecommendedService.Result.NOTHING_TO_UNDO, RecommendedService.undo(plugin, "modules"));
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive() || type == void.class) {
            return null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        return 0L;
    }
}
