/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.Test;

class ZnRootCommandModuleAliasTest {

    @Test
    void aliasesResolveBeforeModuleIds() {
        assertEquals("toolkit", ZnRootCommand.moduleFor("prank"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("pranks"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("ban"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("back"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("spawn"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("craft"));
        assertEquals("homes", ZnRootCommand.moduleFor("sethome"));
        assertEquals("homes", ZnRootCommand.moduleFor("delhome"));
        assertEquals("debug", ZnRootCommand.moduleFor("debug"));
        assertEquals("debug", ZnRootCommand.moduleFor("dbg"));
        assertNull(ZnRootCommand.moduleFor("missing"));
    }
}
