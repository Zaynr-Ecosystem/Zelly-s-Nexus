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
package dev.zellys.nexus.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GuideBookLimitTest {
    @Test
    void limitBlocksAtMaxAndZeroIsUnlimited() {
        assertFalse(GuideService.limitReached(3, 2));
        assertTrue(GuideService.limitReached(3, 3));
        assertTrue(GuideService.limitReached(1, 5));
        assertFalse(GuideService.limitReached(0, 999));
        assertFalse(GuideService.limitReached(-1, 999));
    }

    @Test
    void cooldownRoundsUpAndEndsAtZero() {
        assertEquals(300, GuideService.cooldownLeftSeconds(1_000, 300, 1_000));
        assertEquals(300, GuideService.cooldownLeftSeconds(1_000, 300, 1_001));
        assertEquals(1, GuideService.cooldownLeftSeconds(1_000, 300, 300_999));
        assertEquals(0, GuideService.cooldownLeftSeconds(1_000, 300, 301_000));
        assertEquals(0, GuideService.cooldownLeftSeconds(0, 0, 5));
        assertEquals(0, GuideService.cooldownLeftSeconds(0, 300, 1_000_000));
    }
}
