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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class MenuOriginsTest {
    @Test
    void markIsAdoptedByTheNextDialogOnly() {
        UUID id = UUID.randomUUID();
        assertNull(MenuOrigins.peek(id));
        MenuOrigins.mark(id, MenuOrigins.HK_HUB);
        assertNull(MenuOrigins.peek(id), "not active until a dialog shows");
        MenuOrigins.touch(id);
        assertEquals(MenuOrigins.HK_HUB, MenuOrigins.peek(id));
        MenuOrigins.touch(id);
        assertEquals(MenuOrigins.HK_HUB, MenuOrigins.peek(id), "chain keeps it");
        MenuOrigins.clear(id);
        assertNull(MenuOrigins.peek(id));
    }
}
