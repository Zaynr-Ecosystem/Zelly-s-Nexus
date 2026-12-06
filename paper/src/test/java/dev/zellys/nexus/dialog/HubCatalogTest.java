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

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class HubCatalogTest {
    private static final Set<String> ALL = Set.of("toolkit", "homes", "warps", "clans", "chat", "auth");

    private static List<String> hub(Set<String> on, Set<String> perms, boolean admin, List<String> extras, boolean ignored) {
        return HubCatalog.entries(on::contains, perms::contains, admin, false, extras);
    }

    @Test
    void allModulesOffLeavesOnlyAboutForAPlayerAndTheEmptyStateApplies() {
        List<String> ids = hub(Set.of(), Set.of(), false, List.of("guide"), true);
        assertEquals(List.of("guide", "about"), ids);
        assertEquals(0, HubCatalog.featureCount(ids));
    }

    @Test
    void theModulesEntryNeedsItsPermissionAndSitsBeforeAbout() {
        List<String> ids = hub(Set.of(), Set.of("zn.admin", "zn.modules"), true, List.of("guide"), true);
        assertEquals(List.of("guide", "modules", "about", "admin"), ids);
        assertEquals(0, HubCatalog.featureCount(ids));
        assertFalse(hub(ALL, Set.of(), false, List.of(), false).contains("modules"));
        assertTrue(hub(ALL, Set.of("zn.modules"), false, List.of(), false).contains("modules"));
    }

    @Test
    void allOnShowsEverythingThePlayerMayUseInGroupOrder() {
        List<String> ids = hub(ALL, Set.of("zn.homes.use", "zn.warps.use"), false, List.of("economy", "trade", "guide"), false);
        assertEquals(List.of("teleport", "homes", "warps", "clans", "players", "chat", "toolkit", "auth",
            "economy", "trade", "guide", "about"), ids);
        assertEquals(10, HubCatalog.featureCount(ids));
    }

    @Test
    void oneModuleOnShowsOnlyItsEntries() {
        assertEquals(List.of("clans", "players", "about"), hub(Set.of("clans"), Set.of(), false, List.of(), true));
        assertEquals(List.of("chat", "about"), hub(Set.of("chat"), Set.of(), false, List.of(), true));
    }

    @Test
    void homesAndWarpsNeedBothTheModuleAndThePermission() {
        assertFalse(hub(Set.of("homes", "warps"), Set.of(), false, List.of(), false).contains("homes"));
        assertFalse(hub(Set.of("homes", "warps"), Set.of(), false, List.of(), false).contains("warps"));
        assertFalse(hub(Set.of(), Set.of("zn.homes.use"), false, List.of(), false).contains("homes"));
        assertTrue(hub(Set.of("homes"), Set.of("zn.homes.use"), false, List.of(), false).contains("homes"));
        assertTrue(hub(Set.of("warps"), Set.of("zn.warps.use"), false, List.of(), false).contains("warps"));
    }

    @Test
    void adminEntryAppearsOnlyForAdminsAndPrankOnlyWhenAllowed() {
        assertFalse(hub(ALL, Set.of(), false, List.of(), false).contains("admin"));
        assertTrue(hub(ALL, Set.of(), true, List.of(), false).contains("admin"));
        assertTrue(HubCatalog.entries(ALL::contains, p -> true, false, true, List.of()).contains("prank"));
    }
}
