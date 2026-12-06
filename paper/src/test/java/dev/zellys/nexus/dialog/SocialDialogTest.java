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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.toolkit.commands.player.NicknameCommand;
import org.junit.jupiter.api.Test;

class SocialDialogTest {
    @Test
    void formTextCannotInjectASecondCommand() {
        assertEquals("hi there op me", SocialDialog.clean("hi\nthere /op me"));
        assertEquals("Steve", SocialDialog.clean("  Steve  "));
    }

    @Test
    void nicknamesAreValidated() {
        assertTrue(NicknameCommand.validNick("Zar_99", 16));
        assertFalse(NicknameCommand.validNick("ab", 16));
        assertFalse(NicknameCommand.validNick("<red>Admin", 16));
        assertFalse(NicknameCommand.validNick("a".repeat(17), 16));
    }

    @Test
    void legacyClientCheckIsNeutralWithoutViaVersion() {
        assertEquals(-1, LegacyClients.protocol(java.util.UUID.randomUUID()));
    }
}
