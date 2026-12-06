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
package dev.zellys.nexus.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.world.WorldProfile;
import java.util.Collections;
import java.util.Map;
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
            if ("world_pvp".equalsIgnoreCase(name)) {
                return new WorldProfile("world_pvp", "PvP", "pvp", "pvp", "pvp", true, true, false);
            }
            return null;
        });

        WorldProfile profile = service.resolve("world_pvp");
        assertNotNull(profile);
        assertEquals("world_pvp", profile.worldName());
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

    @Test
    void unconfiguredGuardWorldFallsThroughToMultiverseAlias() {
        Object guardStub = new Object() {
            @SuppressWarnings("unused")
            public Map<String, Object> findConfiguredProfileData(String world) {
                if ("world_pvp".equalsIgnoreCase(world)) {
                    return Map.of("world", "world_pvp", "alias", "PvP", "chat_profile", "pvp",
                            "tab_profile", "pvp", "death_profile", "pvp", "pvp", true,
                            "allow_pranks", true, "keep_inventory", false);
                }
                return Collections.emptyMap();
            }

            @SuppressWarnings("unused")
            public Map<String, Object> getProfileData(String world) {
                return Map.of("world", world, "alias", world, "chat_profile", "default");
            }
        };
        service.setGuardServiceOverride(guardStub);
        service.setMultiverseLookupOverride(name -> "hub_world".equalsIgnoreCase(name) ? "Hub" : null);

        WorldProfile unconfigured = service.resolve("hub_world");
        assertEquals("hub_world", unconfigured.worldName());
        assertEquals("Hub", unconfigured.alias());

        WorldProfile configured = service.resolve("world_pvp");
        assertEquals("PvP", configured.alias());
        assertEquals("pvp", configured.chatProfile());
    }

    @Test
    void legacyGuardServiceWithoutFindConfiguredFallsBackToGetProfileData() {
        Object legacyGuardStub = new Object() {
            @SuppressWarnings("unused")
            public Map<String, Object> getProfileData(String world) {
                return Map.of("world", world, "alias", "LegacyAlias", "chat_profile", "legacy");
            }
        };
        service.setGuardServiceOverride(legacyGuardStub);

        WorldProfile resolved = service.resolve("legacy_world");
        assertEquals("LegacyAlias", resolved.alias());
        assertEquals("legacy", resolved.chatProfile());
    }
}
