/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class DialogPagerTest {

    @Test
    void testCalculatePages() {
        assertEquals(1, DialogPager.calculatePages(0, 8));
        assertEquals(1, DialogPager.calculatePages(8, 8));
        assertEquals(2, DialogPager.calculatePages(9, 8));
        assertEquals(2, DialogPager.calculatePages(16, 8));
        assertEquals(3, DialogPager.calculatePages(17, 8));
    }

    @Test
    void testClampPage() {
        assertEquals(0, DialogPager.clampPage(-1, 3));
        assertEquals(0, DialogPager.clampPage(0, 3));
        assertEquals(1, DialogPager.clampPage(1, 3));
        assertEquals(2, DialogPager.clampPage(2, 3));
        assertEquals(2, DialogPager.clampPage(5, 3));
        assertEquals(0, DialogPager.clampPage(5, 1));
        assertEquals(0, DialogPager.clampPage(0, 0));
    }

    @Test
    void testSlice() {
        List<String> items = List.of("a", "b", "c", "d", "e", "f", "g", "h", "i", "j");
        List<String> page0 = DialogPager.slice(items, 0, 8);
        assertEquals(8, page0.size());
        assertEquals("a", page0.get(0));
        assertEquals("h", page0.get(7));

        List<String> page1 = DialogPager.slice(items, 1, 8);
        assertEquals(2, page1.size());
        assertEquals("i", page1.get(0));
        assertEquals("j", page1.get(1));

        List<String> empty = DialogPager.slice(List.of(), 0, 8);
        assertTrue(empty.isEmpty());
    }
}
