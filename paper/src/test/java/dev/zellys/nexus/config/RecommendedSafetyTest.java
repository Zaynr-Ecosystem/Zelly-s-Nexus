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

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RecommendedSafetyTest {
    @Test
    void recommendedReplacesOnlyRiskyValues() {
        YamlConfiguration auth = new YamlConfiguration();
        auth.set("min-password-length", 4);
        auth.set("premium.proxy-trust", true);
        assertEquals(Map.of("min-password-length", 8, "premium.proxy-trust", false),
                RecommendedService.safeFixes(auth, "auth"));
        auth.set("min-password-length", 12);
        auth.set("premium.proxy-trust", false);
        assertEquals(Map.of(), RecommendedService.safeFixes(auth, "auth"));

        YamlConfiguration inventory = new YamlConfiguration();
        inventory.set("inspector.allow-modification", true);
        assertEquals(Map.of("inspector.allow-modification", false), RecommendedService.safeFixes(inventory, "inventory"));
    }
}
