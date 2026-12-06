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
package dev.zellys.nexus.command;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigCliTest {
    @Test
    void consoleControlLimitsVerbs() {
        assertTrue(ConfigCli.allowed("full", "set"));
        assertTrue(ConfigCli.allowed(null, "set"));
        assertTrue(ConfigCli.allowed("toggles", "enable"));
        assertFalse(ConfigCli.allowed("toggles", "set"));
        assertFalse(ConfigCli.allowed("off", "modules"));
    }

    @Test
    void valuesKeepTheKindOfTheSetting() {
        assertEquals(false, ConfigCli.parse(true, "off"));
        assertNull(ConfigCli.parse(true, "yes please"));
        assertEquals(5, ConfigCli.parse(1, " 5 "));
        assertNull(ConfigCli.parse(1, "five"));
        assertNull(ConfigCli.parse(1.5, "NaN"));
        assertEquals(List.of("a", "b"), ConfigCli.parse(List.of(), "a, b"));
        assertEquals("hello world", ConfigCli.parse("x", "hello world"));
    }
}
