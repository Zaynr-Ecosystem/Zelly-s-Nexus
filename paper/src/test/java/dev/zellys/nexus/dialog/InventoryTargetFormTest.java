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
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class InventoryTargetFormTest {

    @Test
    void offeredActionsFollowPermissions() {
        assertEquals(List.of("see", "endersee", "clear", "clone"),
                InventoryDialog.targetActions(action -> true));
        assertEquals(List.of("see", "clone"),
                InventoryDialog.targetActions(Set.of("see", "clone")::contains));
        assertTrue(InventoryDialog.targetActions(action -> false).isEmpty());
    }

    @Test
    void commandUsesChosenActionAndPlayer() {
        assertEquals("zn inventory endersee Bob",
                InventoryDialog.targetCommand(DialogFormValues.of(Map.of("action", "endersee", "target", "Bob"))));
    }

    @Test
    void onlyClearNeedsConfirmation() {
        assertTrue(InventoryDialog.needsConfirmation("clear"));
        assertFalse(InventoryDialog.needsConfirmation("see"));
        assertFalse(InventoryDialog.needsConfirmation("clone"));
    }
}
