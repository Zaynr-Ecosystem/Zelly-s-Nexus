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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

class DialogWidthTest {

    @Test
    void textWidthFollowsTheDefaultFont() {
        assertEquals(0, DialogWidth.textWidth(""));
        assertEquals(6 + 2 + 3 + 4, DialogWidth.textWidth("ail "));
        assertEquals(6 * 3, DialogWidth.textWidth("ABC"));
    }

    @Test
    void shortLabelsKeepThePreferredWidth() {
        assertEquals(220, DialogWidth.uniform(labels("Home", "Back", "Next"), 2, 600, 220, 0));
    }

    @Test
    void aGridHasOneWidthThatFitsItsLongestLabelAndPicture() {
        String longLabel = "Session persistence disabled for this world";
        int width = DialogWidth.uniform(labels("Home", longLabel), 2, 600, 150, DialogSprites.WIDTH);
        assertTrue(width >= DialogWidth.textWidth(longLabel) + DialogSprites.WIDTH + 4, "label must fit: " + width);
    }

    @Test
    void aRowNeverPassesTheConfiguredWidth() {
        String huge = "Local format: [L] <prefix><player><suffix>: <message> and more text";
        assertTrue(3 * DialogWidth.uniform(labels(huge, huge, huge), 3, 600, 220, 0) <= 600);
        assertTrue(DialogWidth.fits(Component.text("Trades: 10"), 600));
        assertTrue(!DialogWidth.fits(Component.text(huge), 600));
    }

    @Test
    void boldTextIsOnePixelWiderPerCharacterAlsoWhenInherited() {
        Component bold = Component.empty().decorate(net.kyori.adventure.text.format.TextDecoration.BOLD)
                .append(Component.text("ABC"));
        assertEquals(6 * 3 + 3, DialogWidth.width(bold));
        assertEquals(6 * 3, DialogWidth.width(Component.text("ABC")));
    }

    private static List<Component> labels(String... values) {
        return java.util.Arrays.stream(values).<Component>map(Component::text).toList();
    }
}
