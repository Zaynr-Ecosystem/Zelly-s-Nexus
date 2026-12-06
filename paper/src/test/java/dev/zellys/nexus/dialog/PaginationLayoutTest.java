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
package dev.zellys.nexus.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

/** Prev and Next always share the last grid row, in the same place on every page. */
class PaginationLayoutTest {

    private static DialogButton b(String id) {
        return new DialogButton(id, Component.text(id), Component.empty(), p -> { });
    }

    private static List<DialogButton> page(int items, boolean prevActive, boolean nextActive) {
        List<DialogButton> l = new ArrayList<>();
        for (int i = 0; i < items; i++) {
            l.add(b("item_" + i));
        }
        l.add(b(prevActive ? "prev" : "prev_disabled"));
        l.add(b(nextActive ? "next" : "next_disabled"));
        return l;
    }

    private static void assertBprRow(DialogChrome.VanillaLayout layout, int items) {
        List<DialogButton> grid = layout.grid();
        int n = grid.size();
        assertEquals(3, layout.columns());
        assertEquals(0, n % 3, "grid is whole rows");
        assertTrue(grid.get(n - 3).id().startsWith("prev"), grid.toString());
        assertEquals("back", grid.get(n - 2).id());
        assertTrue(grid.get(n - 1).id().startsWith("next"), grid.toString());
        long fillers = grid.stream().filter(x -> DialogChrome.SPACER_ID.equals(x.id())).count();
        assertEquals((items + 2) / 3 * 3 - items, fillers, "only the row above the footer is completed");
    }

    @Test
    void prevHomeNextRowOnEveryCountAndPage() {
        for (int items = 1; items <= 12; items++) {
            for (boolean[] st : new boolean[][] {{false, true}, {true, true}, {true, false}}) {
                var layout = DialogChrome.vanillaLayout(page(items, st[0], st[1]), b("back"), 2);
                assertBprRow(layout, items);
                assertNull(layout.bottom());
            }
        }
    }

    @Test
    void screensWithoutPagesAreOneBlockWithoutBlankButtonsOrIdleArrows() {
        for (int items = 1; items <= 12; items++) {
            var layout = DialogChrome.vanillaLayout(page(items, false, false), b("back"), 3);
            assertEquals(items, layout.grid().size(), layout.grid().toString());
            assertEquals(items <= 3 ? 1 : 2, layout.columns());
            assertEquals("back", layout.bottom().id());
        }
    }

    @Test
    void singlePageKeepsTheExitAtTheBottom() {
        List<DialogButton> l = new ArrayList<>(List.of(b("a"), b("b"), b("c")));
        var layout = DialogChrome.vanillaLayout(l, b("back"), 2);
        assertEquals(3, layout.grid().size());
        assertEquals(1, layout.columns());
        assertEquals("back", layout.bottom().id());
    }

    @Test
    void theSearchButtonLeadsTheGridWithoutBlankButtons() {
        var layout = DialogChrome.vanillaLayout(List.of(b("a")), null, 2, b("search_submit"));
        assertEquals(List.of("search_submit", "a"), layout.grid().stream().map(DialogButton::id).toList());
        assertEquals(1, layout.columns());
    }
}
