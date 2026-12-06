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

import org.bukkit.permissions.Permissible;

public enum PermissionTiers {
    T1("zn.admin.t1"),
    T2("zn.admin.t2"),
    T3("zn.admin.t3"),
    OWNER("zn.admin.owner"),
    CUSTOM("zn.admin.custom");

    public static final String ADMIN = "zn.admin";

    private final String node;

    PermissionTiers(String node) {
        this.node = node;
    }

    public String node() {
        return node;
    }

    public boolean allows(Permissible sender, boolean tiersEnabled) {
        if (sender == null) {
            return false;
        }
        if (!tiersEnabled) {
            return admin(sender);
        }
        if (sender.hasPermission(OWNER.node)) {
            return true;
        }
        for (PermissionTiers tier : values()) {
            if (tier != CUSTOM && tier.ordinal() >= ordinal() && sender.hasPermission(tier.node)) {
                return true;
            }
        }
        return false;
    }

    public static boolean admin(Permissible sender) {
        return sender != null && sender.hasPermission(ADMIN);
    }

    public static boolean owner(Permissible sender, boolean tiersEnabled) {
        if (sender == null) {
            return false;
        }
        return tiersEnabled ? sender.hasPermission(OWNER.node) : admin(sender);
    }
}
