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
import java.util.Map;
import org.junit.jupiter.api.Test;

class TeleportRequestFormTest {

    @Test
    void candidatesExcludeSelfAndAreSortedIgnoringCase() {
        assertEquals(List.of("alice", "Bob", "carl"),
                TeleportDialog.requestCandidates(List.of("carl", "Me", "Bob", "alice"), "Me"));
    }

    @Test
    void noOtherPlayersGivesNoCandidates() {
        assertTrue(TeleportDialog.requestCandidates(List.of("Me"), "Me").isEmpty());
    }

    @Test
    void requestCommandUsesTpaOrTpahereForTheChosenPlayer() {
        assertEquals("zn toolkit tpa Bob",
                TeleportDialog.requestCommand(DialogFormValues.of(Map.of("target", "Bob", "here", false))));
        assertEquals("zn toolkit tpahere Bob",
                TeleportDialog.requestCommand(DialogFormValues.of(Map.of("target", "Bob", "here", true))));
    }

    @Test
    void formOffersOnlyOnlinePlayersAsDropdownOptions() {
        List<DialogFormField> fields = TeleportDialog.requestFields(new dev.zellys.nexus.common.translation.Translator("en"), List.of("alice", "Bob"));
        DialogFormField.Dropdown target = (DialogFormField.Dropdown) fields.get(0);
        assertEquals(List.of("alice", "Bob"), target.options().stream().map(DialogFormField.Option::id).toList());
        assertTrue(fields.get(1) instanceof DialogFormField.Toggle);
    }
}
