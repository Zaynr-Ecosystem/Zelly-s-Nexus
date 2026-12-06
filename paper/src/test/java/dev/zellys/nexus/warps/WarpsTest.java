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
package dev.zellys.nexus.warps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.Set;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WarpsTest {
    private WarpsService service;

    @BeforeEach
    void setUp() {
        service = new WarpsService(null);
    }

    @Test
    void testWarpRecord() {
        WarpRecord record = new WarpRecord("spawn", "world", 0.5, 64.0, 0.5, 180.0f, 0.0f);
        assertEquals("spawn", record.name());
        assertEquals("world", record.world());
        assertEquals(0.5, record.x());
        assertEquals(64.0, record.y());
        assertEquals(0.5, record.z());
        assertEquals(180.0f, record.yaw());
        assertEquals(0.0f, record.pitch());

        WarpRecord renamed = record.withName("hub");
        assertEquals("hub", renamed.name());
        assertEquals(record.world(), renamed.world());
    }

    @Test
    void testInitialServiceState() {
        assertTrue(service.getAllWarps().isEmpty());
        assertNull(service.getWarp("spawn"));
        assertNull(service.getWarp(null));
    }

    @Test
    void testDeleteAndRenameNonExistent() {
        assertFalse(service.deleteWarp("nonexistent"));
        assertFalse(service.deleteWarp(null));
        assertFalse(service.renameWarp("old", "new"));
        assertFalse(service.renameWarp(null, "new"));
        assertFalse(service.renameWarp("old", null));
        assertFalse(service.renameWarp("old", "  "));
    }

    @Test
    void testCanAccessWarpWithoutPerWarpPermission() {
        Player user = createMockPlayer(Set.of("zn.warps.use"));
        assertTrue(service.canAccessWarp(user, "spawn"));

        Player admin = createMockPlayer(Set.of("zn.warps.admin"));
        assertTrue(service.canAccessWarp(admin, "spawn"));

        Player noPerm = createMockPlayer(Set.of());
        assertFalse(service.canAccessWarp(noPerm, "spawn"));

        assertFalse(service.canAccessWarp(null, "spawn"));
    }

    private Player createMockPlayer(Set<String> perms) {
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("hasPermission")) {
                        return perms.contains(args[0]);
                    }
                    if (method.getName().equals("getName")) {
                        return "TestPlayer";
                    }
                    return null;
                }
        );
    }
}
