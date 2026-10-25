/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.thor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ThorTest {
    private ThorService service;

    @BeforeEach
    void setUp() {
        service = new ThorService(null);
    }

    @Test
    void testDefaults() {
        assertTrue(service.isSafeMode());
        assertFalse(service.isFire());
        assertEquals(5.0, service.damage());
        assertEquals(1, service.strikeCount());
        assertTrue(service.isParticles());
    }

    @Test
    void testSafeModeToggle() {
        service.setSafeMode(false);
        assertFalse(service.isSafeMode());
        service.setSafeMode(true);
        assertTrue(service.isSafeMode());
    }

    @Test
    void testFireToggle() {
        service.setFire(true);
        assertTrue(service.isFire());
        service.setFire(false);
        assertFalse(service.isFire());
    }

    @Test
    void testDamageClamping() {
        service.setDamage(12.5);
        assertEquals(12.5, service.damage());

        service.setDamage(-3.0);
        assertEquals(0.0, service.damage());
    }

    @Test
    void testStrikeCountClamping() {
        service.setStrikeCount(5);
        assertEquals(5, service.strikeCount());

        service.setStrikeCount(0);
        assertEquals(1, service.strikeCount());

        service.setStrikeCount(20);
        assertEquals(10, service.strikeCount());
    }

    @Test
    void testParticlesToggle() {
        service.setParticles(false);
        assertFalse(service.isParticles());
    }

    @Test
    void testStrikeNullTargets() {
        assertFalse(service.strikePlayer(null, 1));
        assertFalse(service.strikeCursor(null, 1));
    }
}
