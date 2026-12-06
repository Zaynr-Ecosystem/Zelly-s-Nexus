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
package dev.zellys.nexus.clans;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.tab.HudPlaceholders;
import java.util.List;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.junit.jupiter.api.Test;

class ClanColorsTest {
    @Test
    void acceptsTheSixteenNamesAndHexOnly() {
        assertEquals(16, ClanColors.NAMES.stream().map(ClanColors::parse).distinct().count());
        assertEquals(TextColor.color(0xFF8800), ClanColors.parse("#FF8800"));
        assertNull(ClanColors.parse("#FF88"));
        assertNull(ClanColors.parse("<red>"));
    }

    @Test
    void theTagShowsTheWholeNameInTheClanColour() {
        var tag = ClanColors.tag("tab.tablist.clan-tag-format", "TheVeryLongClanName", NamedTextColor.AQUA);
        String plain = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(tag);
        assertEquals("[TheVeryLongClanName] ", plain);
        assertEquals("aqua", net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().serialize(tag).replaceAll("^<(\\w+)>.*", "$1"));
    }

    @Test
    void everyArgumentAndColourIsExplainedInBothLanguages() {
        for (String language : List.of("en", "es")) {
            Translator t = new Translator(language);
            HudPlaceholders.help(t).forEach(line -> assertEquals(false, line.contains("tab.argument."), line));
            ClanColors.NAMES.forEach(name -> {
                String label = t.getRaw("clan.color.name." + name);
                assertNotNull(label);
                assertEquals(false, label.startsWith("clan.color."), label);
            });
        }
    }
}
