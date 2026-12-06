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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.Test;

class ZnRootCommandModuleAliasTest {

    @Test
    void canonicalModulesResolveAndAliasesReturnNull() {
        assertEquals("toolkit", ZnRootCommand.moduleFor("prank"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("ban"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("back"));
        assertEquals("toolkit", ZnRootCommand.moduleFor("spawn"));
        assertEquals("debug", ZnRootCommand.moduleFor("debug"));
        assertNull(ZnRootCommand.moduleFor("pranks"));
        assertNull(ZnRootCommand.moduleFor("craft"));
        assertNull(ZnRootCommand.moduleFor("sethome"));
        assertNull(ZnRootCommand.moduleFor("delhome"));
        assertNull(ZnRootCommand.moduleFor("setwarp"));
        assertNull(ZnRootCommand.moduleFor("delwarp"));
        assertNull(ZnRootCommand.moduleFor("warpinfo"));
        assertNull(ZnRootCommand.moduleFor("dbg"));
        assertNull(ZnRootCommand.moduleFor("missing"));
    }
}
