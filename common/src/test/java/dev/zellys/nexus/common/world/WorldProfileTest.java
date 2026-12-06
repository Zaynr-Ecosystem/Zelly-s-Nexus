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
