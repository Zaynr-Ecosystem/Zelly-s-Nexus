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
package dev.zellys.nexus.toolkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import java.util.Map;

public final class ToolkitDataTest {

    @Test
    void kitCooldownCountsDown() {
        assertEquals(30L, ToolkitData.kitCooldownLeft(60L, 1000L, 1030L));
        assertEquals(0L, ToolkitData.kitCooldownLeft(60L, 1000L, 2000L));
        assertEquals(0L, ToolkitData.kitCooldownLeft(0L, 1000L, 1001L));
        assertEquals(0L, ToolkitData.kitCooldownLeft(60L, null, 1030L));
    }

    @Test
    void kitLastUsedRoundTrips() {
        UUID id = UUID.randomUUID();
        Map<UUID, Long> original = new java.util.concurrent.ConcurrentHashMap<>();
        original.put(id, 1234L);
        Map<String, Object> encoded = ToolkitData.encodeLastUsed(original);
        Map<UUID, Long> decoded = ToolkitData.decodeLastUsed(encoded);
        assertEquals(original, decoded);
        encoded.put("not-a-uuid", 5L);
        assertEquals(original, ToolkitData.decodeLastUsed(encoded));
        assertTrue(ToolkitData.decodeLastUsed(null).isEmpty());
    }
}
