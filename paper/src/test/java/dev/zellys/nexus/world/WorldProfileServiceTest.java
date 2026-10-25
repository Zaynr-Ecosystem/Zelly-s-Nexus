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
package dev.zellys.nexus.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.world.WorldProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WorldProfileServiceTest {

    private WorldProfileService service;

    @BeforeEach
    void setUp() {
        service = new WorldProfileService(null);
    }

    @Test
    void resolvesGuardProfileWhenPresent() {
        service.setGuardLookupOverride(name -> {
            if ("hk4_pvp".equalsIgnoreCase(name)) {
                return new WorldProfile("hk4_pvp", "PvP", "pvp", "pvp", "pvp", true, true, false);
            }
            return null;
        });

        WorldProfile profile = service.resolve("hk4_pvp");
        assertNotNull(profile);
        assertEquals("hk4_pvp", profile.worldName());
        assertEquals("PvP", profile.alias());
        assertEquals("pvp", profile.chatProfile());
        assertTrue(profile.pvp());
    }

    @Test
    void resolvesMultiverseAliasWhenGuardAbsent() {
        service.setGuardLookupOverride(name -> null);
        service.setMultiverseLookupOverride(name -> "world".equalsIgnoreCase(name) ? "Mundo" : null);

        WorldProfile profile = service.resolve("world");
        assertNotNull(profile);
        assertEquals("world", profile.worldName());
        assertEquals("Mundo", profile.alias());
    }

    @Test
    void fallsBackToDefaultProfile() {
        WorldProfile profile = service.resolve("unknown_world");
        assertNotNull(profile);
        assertEquals("unknown_world", profile.worldName());
        assertEquals("unknown_world", profile.alias());
        assertEquals("default", profile.chatProfile());
    }
}
