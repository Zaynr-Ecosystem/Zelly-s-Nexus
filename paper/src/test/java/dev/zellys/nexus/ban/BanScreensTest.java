/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.ban;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import java.util.Date;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class BanScreensTest {

    private final BanScreens screens = new BanScreens(() -> new Translator("en"), new NexusConfig.BanSettings());

    @Test
    void tempBanScreenFillsEveryPlaceholder() {
        Date created = new Date(System.currentTimeMillis());
        Date expires = new Date(System.currentTimeMillis() + 7L * 24L * 3600L * 1000L + 3600L * 1000L);
        String text = PlainTextComponentSerializer.plainText().serialize(screens.banTemp("Bob", "Zar", "griefing", created, expires));
        assertTrue(text.contains("Zar"));
        assertTrue(text.contains("griefing"));
        assertTrue(text.contains("the server"));
        assertTrue(text.contains("7d"));
        assertFalse(text.contains("<"));
    }

    @Test
    void permBanScreenSaysPermanent() {
        String text = PlainTextComponentSerializer.plainText().serialize(screens.banPerm("Bob", "Zar", "cheating", new Date(0L)));
        assertTrue(text.contains("permanently banned"));
        assertFalse(text.contains("<"));
    }

    @Test
    void kickScreenCarriesOnlyTheReason() {
        String text = PlainTextComponentSerializer.plainText().serialize(screens.kick("being rude"));
        assertTrue(text.contains("being rude"));
        assertFalse(text.contains("<"));
    }

    @Test
    void suspendScreenMentionsTheSuspendWord() {
        Date created = new Date(System.currentTimeMillis());
        Date expires = new Date(System.currentTimeMillis() + 3600L * 1000L);
        String text = PlainTextComponentSerializer.plainText().serialize(screens.suspend("Bob", "Zar", "cooling off", created, expires));
        assertTrue(text.contains("suspended"));
        assertFalse(text.contains("<"));
    }
}
