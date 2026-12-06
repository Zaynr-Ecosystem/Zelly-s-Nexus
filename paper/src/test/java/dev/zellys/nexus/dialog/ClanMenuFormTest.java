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

import dev.zellys.nexus.clans.ClanMenu;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ClanMenuFormTest {

    @Test
    void inviteCandidatesAreOnlinePlayersWithoutClanExceptSelf() {
        assertEquals(List.of("ann", "Zed"),
                ClanMenu.inviteCandidates(List.of("Zed", "Me", "bob", "ann"), "Me", Set.of("bob")));
    }

    @Test
    void formCommandsUseTheChosenValues() {
        assertEquals("zn clans invite ann", ClanMenu.inviteCommand(DialogFormValues.of(Map.of("target", "ann"))));
        assertEquals("zn clans description Our base", ClanMenu.descriptionCommand(DialogFormValues.of(Map.of("desc", "  Our base  "))));
        assertEquals("", ClanMenu.descriptionCommand(DialogFormValues.of(Map.of("desc", "   "))));
        assertEquals("zn clans create Wolves", ClanMenu.createCommand(DialogFormValues.of(Map.of("name", " Wolves "))));
        assertEquals("", ClanMenu.createCommand(DialogFormValues.of(Map.of("name", "two words"))));
    }
}
