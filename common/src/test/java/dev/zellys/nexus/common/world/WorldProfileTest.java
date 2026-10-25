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
package dev.zellys.nexus.common.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public final class WorldProfileTest {

    @Test
    void defaultProfileHasValidDefaults() {
        WorldProfile profile = WorldProfile.defaultProfile("survival");
        assertNotNull(profile);
        assertEquals("survival", profile.worldName());
        assertEquals("survival", profile.alias());
        assertEquals("default", profile.chatProfile());
        assertEquals("default", profile.tabProfile());
        assertEquals("default", profile.deathProfile());
        assertTrue(profile.pvp());
        assertTrue(profile.allowPranks());
    }
}
