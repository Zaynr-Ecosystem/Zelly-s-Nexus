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
package dev.zellys.nexus.auth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.Set;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class PrivilegeCheckTest {
    private static OfflinePlayer offline(boolean op) {
        return (OfflinePlayer) Proxy.newProxyInstance(OfflinePlayer.class.getClassLoader(), new Class<?>[] {OfflinePlayer.class},
                (proxy, method, args) -> "isOp".equals(method.getName()) ? op : null);
    }

    private static Player online(Set<String> nodes) {
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[] {Player.class},
                (proxy, method, args) -> "hasPermission".equals(method.getName()) ? nodes.contains(args[0]) : null);
    }

    @Test
    void anOperatorIsPrivilegedOnlineOrOffline() {
        assertTrue(new PrivilegeCheck(null, false).privileged(offline(true), null));
        assertTrue(new PrivilegeCheck((p, n) -> false, true).privileged(offline(true), null));
    }

    @Test
    void bothAdminNodesMakeAnOnlineTargetPrivileged() {
        PrivilegeCheck check = new PrivilegeCheck(null, false);
        assertTrue(check.privileged(offline(false), online(Set.of("zn.admin"))));
        assertTrue(check.privileged(offline(false), online(Set.of("zn.auth.admin"))));
        assertFalse(check.privileged(offline(false), online(Set.of("zn.homes.use"))));
    }

    @Test
    void anOfflineHolderOfAnAdminNodeIsPrivilegedWhenTheLookupAnswers() {
        PrivilegeCheck holder = new PrivilegeCheck((p, node) -> node.equals("zn.admin"), true);
        assertTrue(holder.privileged(offline(false), null));
        PrivilegeCheck plain = new PrivilegeCheck((p, node) -> false, true);
        assertFalse(plain.privileged(offline(false), null));
    }

    @Test
    void anOfflineTargetFailsClosedWhenAPermissionPluginCannotBeAsked() {
        assertTrue(new PrivilegeCheck(null, true).privileged(offline(false), null));
        assertTrue(new PrivilegeCheck((p, n) -> null, true).privileged(offline(false), null));
        assertTrue(new PrivilegeCheck((p, n) -> {
            throw new IllegalStateException("provider down");
        }, true).privileged(offline(false), null));
    }

    @Test
    void withoutAPermissionPluginOnlyOperatorsAreKnownAsPrivileged() {
        assertFalse(new PrivilegeCheck(null, false).privileged(offline(false), null));
    }
}
