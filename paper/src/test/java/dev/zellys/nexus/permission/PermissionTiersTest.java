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
        assertTrue(dev.zellys.nexus.config.RecommendedService.isModule("auth"));
        assertTrue(dev.zellys.nexus.config.RecommendedService.isModule("AUTH"));
        assertFalse(dev.zellys.nexus.config.RecommendedService.isModule("config"));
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
