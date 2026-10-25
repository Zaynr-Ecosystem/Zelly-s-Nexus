/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.whitelist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WhitelistTest {
    private WhitelistService service;

    @BeforeEach
    void setUp() {
        service = new WhitelistService(null);
    }

    @Test
    void testWhitelistStatusWithoutServer() {
        assertFalse(service.isWhitelistEnabled());
        service.setWhitelistEnabled(true);
        assertFalse(service.isWhitelistEnabled());
    }

    @Test
    void testAddRemoveValidation() {
        assertFalse(service.addPlayer(null));
        assertFalse(service.addPlayer(""));
        assertFalse(service.addPlayer("   "));

        assertFalse(service.removePlayer(null));
        assertFalse(service.removePlayer(""));
        assertFalse(service.removePlayer("   "));

        assertFalse(service.isWhitelisted(null));
        assertFalse(service.isWhitelisted("Steve"));
        assertTrue(service.getWhitelistedPlayerNames().isEmpty());
    }

    @Test
    void testFormatKickMessage() {
        Component kick = service.formatKickMessage("Steve");
        assertNotNull(kick);

        String plain = PlainTextComponentSerializer.plainText().serialize(kick);
        assertTrue(plain.contains("the server"));
    }

    @Test
    void testBroadcastChangesDefault() {
        assertTrue(service.broadcastChanges());
    }
}
