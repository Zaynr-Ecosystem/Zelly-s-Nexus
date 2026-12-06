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
package dev.zellys.nexus.command;

import static dev.zellys.nexus.command.CommandVisibilityListener.Verdict.ALLOW;
import static dev.zellys.nexus.command.CommandVisibilityListener.Verdict.CLI_ONLY;
import static dev.zellys.nexus.command.CommandVisibilityListener.Verdict.MENUS_ONLY;
import static dev.zellys.nexus.command.CommandVisibilityListener.decide;
import static org.junit.jupiter.api.Assertions.assertEquals;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class CommandVisibilityListenerTest {
    @Test
    void menusOnAllowsOnlyUserAdminAndBare() {
        assertEquals(ALLOW, decide(true, "/zn"));
        assertEquals(ALLOW, decide(true, "/zn user"));
        assertEquals(ALLOW, decide(true, "/ZN admin"));
        assertEquals(ALLOW, decide(true, "/zn guide topic"));
        assertEquals(MENUS_ONLY, decide(true, "/zn economy pay Steve 5"));
        assertEquals(MENUS_ONLY, decide(true, "/zellysnexus:zn homes"));
        assertEquals(ALLOW, decide(true, "/spawn"));
    }

    @Test
    void menusOffBlocksUserAdminAndMenuOnly() {
        assertEquals(CLI_ONLY, decide(false, "/zn user"));
        assertEquals(CLI_ONLY, decide(false, "/zn admin"));
        assertEquals(CLI_ONLY, decide(false, "/zn menu"));
        assertEquals(ALLOW, decide(false, "/zn homes list"));
        assertEquals(ALLOW, decide(false, "/zn"));
    }

    @Test
    void adminVerbsAreAnsweredByTheCommandItself() {
        assertTrue(CommandVisibilityListener.adminVerb("/zn config"));
        assertTrue(CommandVisibilityListener.adminVerb("/zn Admin debug"));
        assertFalse(CommandVisibilityListener.adminVerb("/zn homes"));
        assertFalse(CommandVisibilityListener.adminVerb("/zn"));
    }
}
