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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ModuleFlagsTest {
    @Test
    void parsesOnOffWords() {
        assertEquals(Boolean.TRUE, ModuleFlags.parse("ON"));
        assertEquals(Boolean.TRUE, ModuleFlags.parse("true"));
        assertEquals(Boolean.FALSE, ModuleFlags.parse("off"));
        assertEquals(Boolean.FALSE, ModuleFlags.parse("disable"));
        assertNull(ModuleFlags.parse("maybe"));
        assertNull(ModuleFlags.parse(null));
    }
}
