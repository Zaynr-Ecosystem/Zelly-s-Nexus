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

import java.util.Map;
import java.util.function.BooleanSupplier;

/** One-off rewrites of stored account data; each one runs only after {@code backup} saved a copy. */
final class AuthMigrations {
    private AuthMigrations() {
    }

    static boolean dropContactData(Map<String, Map<String, Object>> users, BooleanSupplier backup) {
        if (users.values().stream().noneMatch(d -> d.containsKey("email") || d.containsKey("phone")) || !backup.getAsBoolean()) {
            return false;
        }
        users.values().forEach(d -> {
            d.remove("email");
            d.remove("phone");
        });
        return true;
    }

    static boolean renameRetiredMode(Map<String, Map<String, Object>> users, BooleanSupplier backup) {
        if (users.values().stream().noneMatch(d -> "cracked".equals(d.get("mode"))) || !backup.getAsBoolean()) {
            return false;
        }
        users.values().forEach(d -> {
            if ("cracked".equals(d.get("mode"))) {
                d.put("mode", "password");
            }
        });
        return true;
    }
}
