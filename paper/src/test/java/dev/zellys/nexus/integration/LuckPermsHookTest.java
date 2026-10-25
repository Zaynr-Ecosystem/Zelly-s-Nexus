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
package dev.zellys.nexus.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class LuckPermsHookTest {

    @Test
    @DisplayName("LuckPermsHook returns safe fallbacks when uninitialized")
    void testGracefulFallbacks() {
        assertFalse(LuckPermsHook.isAvailable());
        assertEquals("", LuckPermsHook.getPrefix(null));
        assertEquals("", LuckPermsHook.getSuffix(null));
        assertEquals("default", LuckPermsHook.getPrimaryGroup(null));
        assertEquals("fallback", LuckPermsHook.getMetaValue(null, "some.key", "fallback"));
        assertEquals(42, LuckPermsHook.getMetaInt(null, "some.key", 42));
    }

    @Test
    @DisplayName("LuckPermsHook parses meta int safely")
    void testMetaIntParsing() {
        assertEquals(10, LuckPermsHook.getMetaInt(null, "key", 10));
    }
}
