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
package dev.zellys.nexus.jail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JailTest {
    private JailService service;

    @BeforeEach
    void setUp() {
        service = new JailService(null);
    }

    @Test
    void testDurationParsing() {
        assertEquals(30 * 1000L, JailService.parseDurationMillis("30s"));
        assertEquals(15 * 60 * 1000L, JailService.parseDurationMillis("15m"));
        assertEquals(60 * 60 * 1000L, JailService.parseDurationMillis("1h"));
        assertEquals(24 * 60 * 60 * 1000L, JailService.parseDurationMillis("1d"));

        // Defaults on invalid / null / empty
        assertEquals(15 * 60 * 1000L, JailService.parseDurationMillis(null));
        assertEquals(15 * 60 * 1000L, JailService.parseDurationMillis(""));
        assertEquals(15 * 60 * 1000L, JailService.parseDurationMillis("not-a-number"));
    }

    @Test
    void testDurationFormatting() {
        assertEquals("0s", JailService.formatDuration(0));
        assertEquals("45s", JailService.formatDuration(45));
        assertEquals("1m 30s", JailService.formatDuration(90));
        assertEquals("1h 1m", JailService.formatDuration(3665));
        assertEquals("1d 1h", JailService.formatDuration(90000));
    }

    @Test
    void testDefaults() {
        assertEquals("15m", service.defaultDuration());
        assertTrue(service.isChatBlocked());
        assertFalse(service.isCommandBlocked(null));
        assertTrue(service.getJailNames().isEmpty());
        assertNull(service.getJail("default"));
    }

    @Test
    void testJailedRecordExpiration() {
        UUID id = UUID.randomUUID();
        long now = System.currentTimeMillis();

        JailData.JailedRecord expired = new JailData.JailedRecord(
                id.toString(), "Target", "jail1", now - 10000L, "Reason", "world", 0, 64, 0
        );
        assertTrue(expired.isExpired());
        assertEquals(0L, expired.remainingSeconds());

        JailData.JailedRecord active = new JailData.JailedRecord(
                id.toString(), "Target", "jail1", now + 60000L, "Reason", "world", 0, 64, 0
        );
        assertFalse(active.isExpired());
        assertTrue(active.remainingSeconds() > 0);

        JailData.JailedRecord permanent = new JailData.JailedRecord(
                id.toString(), "Target", "jail1", -1L, "Reason", "world", 0, 64, 0
        );
        assertFalse(permanent.isExpired());
        assertEquals(Long.MAX_VALUE, permanent.remainingSeconds());
    }

    @Test
    void testJailLocationRecord() {
        JailData.JailLocation loc = new JailData.JailLocation("solitary", "world_nether", 100.5, 65.0, -200.5, 90.0f, 0.0f);
        assertEquals("solitary", loc.name());
        assertEquals("world_nether", loc.world());
        assertEquals(100.5, loc.x());
        assertEquals(65.0, loc.y());
        assertEquals(-200.5, loc.z());
        assertEquals(90.0f, loc.yaw());
        assertEquals(0.0f, loc.pitch());
    }

    @Test
    void testUnjailNullChecks() {
        assertFalse(service.unjailPlayer((UUID) null));
        assertFalse(service.unjailPlayer((String) null));
        assertFalse(service.isJailed(null));
        assertNull(service.getJailedRecord(null));
    }
}
