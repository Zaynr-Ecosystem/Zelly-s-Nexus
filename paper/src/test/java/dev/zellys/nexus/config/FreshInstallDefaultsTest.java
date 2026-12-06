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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.InputStreamReader;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FreshInstallDefaultsTest {
    @TempDir
    Path dir;

    private YamlConfiguration shipped(String resource) throws Exception {
        try (var in = getClass().getResourceAsStream("/" + resource)) {
            return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }

    /** Writes every shipped module file into the temporary data folder. */
    private void freshInstall() throws Exception {
        for (String module : NexusConfig.MODULE_IDS) {
            Path target = ModuleLayout.configFile(dir.toFile(), module).toPath();
            Files.createDirectories(target.getParent());
            try (var in = getClass().getResourceAsStream("/modules/" + module + "/config.yml")) {
                Files.copy(in, target);
            }
        }
    }

    private Plugin plugin() {
        return (Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(), new Class<?>[] {Plugin.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getDataFolder" -> dir.toFile();
                    case "getLogger" -> Logger.getLogger("NexusTest");
                    default -> null;
                });
    }

    @Test
    void freshInstallEnablesEveryModule() throws Exception {
        freshInstall();
        Set<String> on = NexusConfig.MODULE_IDS.stream()
                .filter(module -> NexusConfig.moduleEnabled(dir.toFile(), null, module))
                .collect(Collectors.toSet());
        assertEquals(Set.copyOf(NexusConfig.MODULE_IDS), on);
    }

    @Test
    void updaterShipsOnAndChecksOnBoot() throws Exception {
        YamlConfiguration updater = shipped("modules/updater/config.yml");
        assertTrue(updater.getBoolean("enabled"));
        assertTrue(updater.getBoolean("check-on-boot"));
        assertFalse(updater.getString("repository", "").isBlank());
        assertTrue(shipped("config.yml").getBoolean("network.update-checks"));
    }

    @Test
    void shippedDefaultsAreSafe() throws Exception {
        YamlConfiguration auth = shipped("modules/auth/config.yml");
        assertEquals(8, auth.getInt("min-password-length"));
        assertFalse(auth.getBoolean("premium.proxy-trust", true));
        assertFalse(shipped("modules/inventory/config.yml").getBoolean("inspector.allow-modification", true));
        YamlConfiguration root = shipped("config.yml");
        for (String url : List.of("help-url", "appeal-url", "store-url", "discord-url")) {
            assertEquals("", root.getString("screens.links." + url), url);
        }
        assertEquals("en", root.getString("language"));
        freshInstall();
        assertEquals(List.of(), RecommendedService.unsafeDefaults(plugin()));
    }

    @Test
    void unsafeValuesAreListedAndNeverChanged() throws Exception {
        freshInstall();
        File auth = ModuleLayout.configFile(dir.toFile(), "auth");
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(auth);
        yaml.set("min-password-length", 4);
        yaml.set("premium.proxy-trust", true);
        yaml.save(auth);

        assertEquals(List.of("auth.min-password-length=4", "auth.premium.proxy-trust=true"),
                RecommendedService.unsafeDefaults(plugin()));
        RecommendedService.applyOnStart(plugin());
        assertEquals(4, YamlConfiguration.loadConfiguration(auth).getInt("min-password-length"));
    }
}
