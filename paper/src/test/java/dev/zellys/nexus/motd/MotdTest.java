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
package dev.zellys.nexus.motd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MotdTest {
    private MotdService service;

    @BeforeEach
    void setUp() {
        service = new MotdService(null);
    }

    @Test
    void testDefaults() {
        assertTrue(service.line1().contains("Zelly's Nexus"));
        assertTrue(service.line2().contains("Welcome"));
        assertEquals("server-icon.png", service.iconFile());
        assertNull(service.cachedIcon());
        assertTrue(service.listAvailableIcons().isEmpty());
    }

    @Test
    void testSetLines() {
        service.setLine1("New Line 1");
        service.setLine2("New Line 2");
        assertEquals("New Line 1", service.line1());
        assertEquals("New Line 2", service.line2());
    }

    @Test
    void testParseTextMiniMessage() {
        Component comp = MotdService.parseText("<gold>Hello</gold> <yellow>World</yellow>");
        assertNotNull(comp);
        String plain = PlainTextComponentSerializer.plainText().serialize(comp);
        assertEquals("Hello World", plain);
    }

    @Test
    void testParseTextLegacy() {
        Component comp = MotdService.parseText("&6Hello &eWorld");
        assertNotNull(comp);
        String plain = PlainTextComponentSerializer.plainText().serialize(comp);
        assertEquals("Hello World", plain);
    }

    @Test
    void testParseTextEmptyOrNull() {
        assertEquals(Component.empty(), MotdService.parseText(null));
        assertEquals(Component.empty(), MotdService.parseText(""));
        assertEquals(Component.empty(), MotdService.parseText("   "));
    }

    @Test
    void testBuildMotdComponent() {
        service.setLine1("<gold>First</gold>");
        service.setLine2("<yellow>Second</yellow>");
        Component motd = service.buildMotdComponent();
        assertNotNull(motd);
        String plain = PlainTextComponentSerializer.plainText().serialize(motd);
        assertTrue(plain.contains("First"));
        assertTrue(plain.contains("Second"));
    }

    @Test
    void testPresetsMapUnmodifiable() {
        assertFalse(service.applyPreset("nonexistent"));
        assertThrows(UnsupportedOperationException.class, () -> service.presets().put("test", new MotdService.Preset("test", "1", "2")));
    }
}
