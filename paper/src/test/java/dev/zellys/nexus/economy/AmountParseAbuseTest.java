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
package dev.zellys.nexus.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTimeout;

import java.math.BigDecimal;
import java.time.Duration;
import org.junit.jupiter.api.Test;

/** Rule 23 abuse case: one chat line such as "/pay Bob 1e99999999" must not cost the server seconds of CPU. */
class AmountParseAbuseTest {
    @Test
    void hugeExponentsAreRefusedFast() {
        assertTimeout(Duration.ofMillis(50), () -> {
            assertNull(EconomyService.parse("1e99999999"));
            assertNull(EconomyService.parse("1e999999999"));
            assertNull(EconomyService.parse("1e-99999999"));
            assertNull(EconomyService.parse("-1E99999999"));
        });
    }

    @Test
    void overlongTextIsRefused() {
        assertNull(EconomyService.parse("1".repeat(EconomyService.MAX_AMOUNT_TEXT + 1)));
    }

    @Test
    void normalAmountsStillParse() {
        assertEquals(new BigDecimal("12.5"), EconomyService.parse("12,5"));
        assertEquals(new BigDecimal("1E+3"), EconomyService.parse("1e3"));
        assertNotNull(EconomyService.parse("100000000000000000000000000000"));
    }
}
