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
package dev.zellys.nexus.ban;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class BanDurationsTest {

    @Test
    void singleUnitsParse() {
        assertEquals(Duration.ofSeconds(45), BanDurations.parse("45s"));
        assertEquals(Duration.ofMinutes(30), BanDurations.parse("30m"));
        assertEquals(Duration.ofHours(12), BanDurations.parse("12h"));
        assertEquals(Duration.ofDays(7), BanDurations.parse("7d"));
        assertEquals(Duration.ofDays(7), BanDurations.parse("1w"));
    }

    @Test
    void bareNumbersAreMinutes() {
        assertEquals(Duration.ofMinutes(90), BanDurations.parse("90"));
    }

    @Test
    void chainsSumTheirUnits() {
        assertEquals(Duration.ofHours(36), BanDurations.parse("1d12h"));
        assertEquals(Duration.ofMinutes(61), BanDurations.parse("1h1m"));
    }

    @Test
    void permanentAliasesReturnNull() {
        assertNull(BanDurations.parse("perm"));
        assertNull(BanDurations.parse("permanent"));
        assertNull(BanDurations.parse("never"));
        assertTrue(BanDurations.isPermanent("PERM"));
    }

    @Test
    void matchesRejectsGarbage() {
        assertFalse(BanDurations.matches("abc"));
        assertFalse(BanDurations.matches("7x"));
        assertFalse(BanDurations.matches(""));
        assertFalse(BanDurations.matches(null));
        assertFalse(BanDurations.matches("1d12"));
        assertThrows(IllegalArgumentException.class, () -> BanDurations.parse("7x"));
    }

    @Test
    void humanFormatsCompactUnits() {
        assertEquals("7d", BanDurations.human(Duration.ofDays(7)));
        assertEquals("1h 30m", BanDurations.human(Duration.ofMinutes(90)));
        assertEquals("45s", BanDurations.human(Duration.ofSeconds(45)));
        assertEquals("2d 5h 10m", BanDurations.human(Duration.ofMinutes(2 * 1440 + 5 * 60 + 10)));
        assertEquals("perm", BanDurations.human(null));
        assertEquals("perm", BanDurations.remaining(null));
    }
}
