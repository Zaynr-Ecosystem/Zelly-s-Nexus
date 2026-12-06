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
package dev.zellys.nexus.homes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HomesTest {
    private HomesService service;

    @BeforeEach
    void setUp() {
        service = new HomesService(null);
    }

    @Test
    void testHomeRecord() {
        HomeRecord record = new HomeRecord("base", "world", 100.5, 64.0, -200.5, 45.0f, 0.0f, false);
        assertEquals("base", record.name());
        assertEquals("world", record.world());
        assertEquals(100.5, record.x());
        assertEquals(64.0, record.y());
        assertEquals(-200.5, record.z());
        assertEquals(45.0f, record.yaw());
        assertEquals(0.0f, record.pitch());
        assertFalse(record.isPublic());

        HomeRecord renamed = record.withName("outpost");
        assertEquals("outpost", renamed.name());
        assertEquals(record.world(), renamed.world());

        HomeRecord pub = record.withPublic(true);
        assertTrue(pub.isPublic());
    }

    @Test
    void testInitialServiceState() {
        UUID uuid = UUID.randomUUID();
        assertTrue(service.getHomes(uuid).isEmpty());
        assertNull(service.getHome(uuid, "base"));
        assertNull(service.getHome(null, "base"));
        assertEquals(3, service.defaultMaxHomes());
        assertEquals(3, service.getMaxHomes(null));
    }

    @Test
    void testDeleteAndRenameNonExistent() {
        UUID uuid = UUID.randomUUID();
        assertFalse(service.deleteHome(uuid, "nonexistent"));
        assertFalse(service.deleteHome(null, "nonexistent"));
        assertFalse(service.renameHome(uuid, "old", "new"));
        assertFalse(service.renameHome(null, "old", "new"));
        assertFalse(service.setPublic(uuid, "base", true));
        assertFalse(service.setPublic(null, "base", true));
    }

    @Test
    void testMaxHomesPermissions() {
        Player normal = createMockPlayer(Set.of());
        assertEquals(3, service.getMaxHomes(normal));

        Player admin = createMockPlayer(Set.of("zn.homes.admin"));
        assertEquals(100, service.getMaxHomes(admin));

        Player unlimited = createMockPlayer(Set.of("zn.homes.limit.unlimited"));
        assertEquals(100, service.getMaxHomes(unlimited));

        PermissionAttachmentInfo limitInfo = new PermissionAttachmentInfo(normal, "zn.homes.limit.10", null, true);
        Player limit10 = createMockPlayerWithPermInfos(Set.of(), Set.of(limitInfo));
        assertEquals(10, service.getMaxHomes(limit10));
    }

    private Player createMockPlayer(Set<String> perms) {
        return createMockPlayerWithPermInfos(perms, Set.of());
    }

    private Player createMockPlayerWithPermInfos(Set<String> perms, Set<PermissionAttachmentInfo> infos) {
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("hasPermission")) {
                        return perms.contains(args[0]);
                    }
                    if (method.getName().equals("getEffectivePermissions")) {
                        return infos;
                    }
                    if (method.getName().equals("getName")) {
                        return "TestPlayer";
                    }
                    if (method.getName().equals("getUniqueId")) {
                        return UUID.randomUUID();
                    }
                    return null;
                }
        );
    }
}
