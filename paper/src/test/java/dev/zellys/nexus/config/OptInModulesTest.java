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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Nothing that changes what players or the server list see is on by default. */
class OptInModulesTest {

    @Test
    void recommendedSetupNeverEnablesOptInModules() {
        for (String module : java.util.Set.of("motd", "tab", "join", "chat")) {
            assertFalse(RecommendedService.RECOMMENDED_MODULES.contains(module), module);
        }
            }

    @Test
    void toolkitDoesNotTeleportNewPlayersByDefault() throws Exception {
        var in = getClass().getResourceAsStream("/modules/toolkit/config.yml");
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        assertFalse(yaml.getBoolean("spawn.on-first-join", true));
    }
}
