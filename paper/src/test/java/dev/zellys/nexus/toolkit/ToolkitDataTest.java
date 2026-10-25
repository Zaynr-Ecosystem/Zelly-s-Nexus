/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.toolkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import java.util.List;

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
