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
