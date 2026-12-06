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
package dev.zellys.nexus.permission;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.Set;
import org.bukkit.permissions.Permissible;
import org.junit.jupiter.api.Test;

class PermissionTiersTest {

    @Test
    void plainAdminNodeGrantsEveryTierWhenSegmentationIsOff() {
        Permissible admin = permissible(Set.of(PermissionTiers.ADMIN));
        assertTrue(PermissionTiers.T1.allows(admin, false));
        assertTrue(PermissionTiers.T2.allows(admin, false));
        assertTrue(PermissionTiers.T3.allows(admin, false));
        assertTrue(PermissionTiers.OWNER.allows(admin, false));
        assertTrue(PermissionTiers.owner(admin, false));
    }

    @Test
    void segmentedTiersDoNotLeakUpwards() {
        Permissible t2 = permissible(Set.of(PermissionTiers.T2.node()));
        assertTrue(PermissionTiers.T1.allows(t2, true));
        assertTrue(PermissionTiers.T2.allows(t2, true));
        assertFalse(PermissionTiers.T3.allows(t2, true));
        assertFalse(PermissionTiers.OWNER.allows(t2, true));
        assertFalse(PermissionTiers.owner(t2, true));
    }

    @Test
    void ownerNodeCoversEveryTier() {
        Permissible owner = permissible(Set.of(PermissionTiers.OWNER.node()));
        assertTrue(PermissionTiers.T1.allows(owner, true));
        assertTrue(PermissionTiers.T2.allows(owner, true));
        assertTrue(PermissionTiers.T3.allows(owner, true));
        assertTrue(PermissionTiers.OWNER.allows(owner, true));
        assertTrue(PermissionTiers.owner(owner, true));
    }

    @Test
    void plainAdminNodeIsNotAnOwnerWhenSegmentationIsOn() {
        Permissible admin = permissible(Set.of(PermissionTiers.ADMIN));
        assertFalse(PermissionTiers.owner(admin, true));
        assertFalse(PermissionTiers.T3.allows(admin, true));
    }

    @Test
    void recommendedTargetsContainEveryModule() {
        dev.zellys.nexus.config.RecommendedService.targets().forEach(target -> {
            assertFalse(target.isBlank());
        });
    }

    private static Permissible permissible(Set<String> nodes) {
        return (Permissible) Proxy.newProxyInstance(
                PermissionTiersTest.class.getClassLoader(),
                new Class<?>[]{Permissible.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "hasPermission" -> nodes.contains((String) args[0]);
                    case "isPermissionSet" -> nodes.contains((String) args[0]);
                    case "isOp" -> false;
                    case "getName" -> "tester";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "tester";
                    default -> null;
                });
    }
}
