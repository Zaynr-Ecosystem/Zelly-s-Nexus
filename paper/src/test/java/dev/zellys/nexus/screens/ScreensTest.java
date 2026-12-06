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
package dev.zellys.nexus.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.ban.BanAudit;
import dev.zellys.nexus.ban.BanScreens;
import dev.zellys.nexus.common.translation.Translator;
import java.util.Date;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ScreensTest {

    private static final Map<String, String> ALL = Map.ofEntries(
            Map.entry("user", "Bob"), Map.entry("staff", "Zar"), Map.entry("reason", "griefing"),
            Map.entry("date", "D"), Map.entry("expires", "E"), Map.entry("remaining", "7d"),
            Map.entry("duration", "7d"), Map.entry("ban-id", "A1B2C3"), Map.entry("eta", "45"),
            Map.entry("players", "20"), Map.entry("max-players", "20"));

    private static BanScreens screens(String language, YamlConfiguration yaml) {
        ScreenSettings settings = ScreenSettings.from(yaml);
        return new BanScreens(() -> new Translator(language), () -> settings, () -> "Nexus");
    }

    private static YamlConfiguration withLinks() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (String link : ScreenSettings.LINKS) {
            yaml.set("links." + link + "-url", "https://zz.test/" + link);
        }
        return yaml;
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    @Test
    void everyDefaultScreenFillsItsPlaceholdersInBothLanguages() {
        for (String language : new String[] {"en", "es"}) {
            BanScreens screens = screens(language, withLinks());
            for (ScreenKind kind : ScreenKind.values()) {
                String text = plain(screens.render(kind, ALL));
                assertTrue(text.contains("Nexus"), kind + " " + language + ": " + text);
                assertFalse(text.contains("<"), kind + " " + language + ": " + text);
                assertTrue(text.contains("https://zz.test/"), kind + " " + language + ": " + text);
                assertTrue(text.split("\n").length > 1, kind + " is multi-line");
            }
        }
    }

    @Test
    void linesWithABlankLinkOrBanIdAreHidden() {
        BanScreens screens = screens("en", new YamlConfiguration());
        for (ScreenKind kind : ScreenKind.values()) {
            assertFalse(plain(screens.render(kind, ALL)).contains("<"), kind.id());
        }
        assertFalse(plain(screens.render(ScreenKind.BAN, ALL)).contains("Appeal"));
        String noId = plain(screens.banPerm("Bob", "Zar", "cheating", new Date(0L), ""));
        assertFalse(noId.contains("#"), noId);
        assertTrue(noId.contains("cheating"), noId);
    }

    @Test
    void aTemporaryBanShowsTheTimeLeftAndTheBanId() {
        long now = System.currentTimeMillis();
        String text = plain(screens("en", new YamlConfiguration()).banTemp("Bob", "Zar", "griefing",
                new Date(now), new Date(now + 7L * 24 * 3600 * 1000 + 3600_000), "A1B2C3"));
        assertTrue(text.contains("7d"), text);
        assertTrue(text.contains("#A1B2C3"), text);
    }

    @Test
    void aCustomTemplateReplacesTheDefaultAndBlankRestoresIt() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("templates.kick", "&cBye <user>\nby <staff>: <reason>");
        assertEquals("Bye Bob\nby Zar: afk", plain(screens("en", yaml).kick("Bob", "Zar", "afk")));
        yaml.set("templates.kick", "");
        assertTrue(plain(screens("en", yaml).kick("Bob", "Zar", "afk")).contains("kicked"));
    }

    @Test
    void playerTextIsNeverReadAsFormatting() {
        String text = plain(screens("en", new YamlConfiguration()).kick("Bob", "Zar", "<red>x"));
        assertTrue(text.contains("<red>x"), text);
    }

    @Test
    void typedTextIsNormalisedAndBounded() {
        assertEquals("a\nb\nc", ScreensService.normalize("  a\\nb\r\nc \n"));
        assertFalse(ScreensService.tooLong("x\n".repeat(11) + "x"));
        assertTrue(ScreensService.tooLong("x\n".repeat(12) + "x"));
        assertTrue(ScreensService.tooLong("x".repeat(ScreensService.MAX_LENGTH + 1)));
    }

    @Test
    void settingsDefaultToEnabledWithTheDefaultDateFormat() {
        ScreenSettings settings = ScreenSettings.defaults();
        assertTrue(settings.enabled());
        assertFalse(settings.maintenanceMode());
        assertEquals(ScreenSettings.DEFAULT_DATE_FORMAT, settings.dateFormat());
        assertEquals("", settings.template(ScreenKind.BAN));
    }

    @Test
    void idsOfOutsideBansAreStableAndReadable() {
        String id = BanAudit.derivedId("Bob", new Date(5L));
        assertEquals(id, BanAudit.derivedId("bob", new Date(5L)));
        assertNotEquals(id, BanAudit.derivedId("bob", new Date(6L)));
        assertTrue(id.matches("[2-9A-HJ-NP-Z]{6}"), id);
    }
}
