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

import dev.zellys.nexus.auth.AuthService.RecoveryRow;
import dev.zellys.nexus.auth.AuthService.RecoveryStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Read-only views of the recovery state of accounts; never a code value. */
final class AuthRecoveryView {
    private AuthRecoveryView() {
    }

    static RecoveryStatus status(Map<String, Map<String, Object>> users, UUID uuid) {
        Map<String, Object> data = uuid == null ? null : users.get(uuid.toString());
        if (data == null) {
            return new RecoveryStatus(false, 0L, 0L);
        }
        return new RecoveryStatus(data.get("recovery_hash") instanceof String,
                data.get("recovery_created") instanceof Number c ? c.longValue() : 0L,
                data.get("recovery_used") instanceof Number u ? u.longValue() : 0L);
    }

    static List<RecoveryRow> overview(Map<String, Map<String, Object>> users, long nowSeconds) {
        List<RecoveryRow> rows = new ArrayList<>();
        for (Map.Entry<String, Map<String, Object>> entry : users.entrySet()) {
            Map<String, Object> data = entry.getValue();
            boolean active = data.get("recovery_hash") instanceof String;
            long used = data.get("recovery_used") instanceof Number u ? u.longValue() : 0L;
            boolean pending = data.get("reset_hash") instanceof String
                    && data.get("reset_expires") instanceof Number n && n.longValue() > nowSeconds;
            if (active || used > 0 || pending) {
                rows.add(new RecoveryRow(UUID.fromString(entry.getKey()), active,
                        data.get("recovery_created") instanceof Number c ? c.longValue() : 0L, used, pending));
            }
        }
        rows.sort(java.util.Comparator.comparingLong((RecoveryRow r) -> Math.max(r.usedAt(), r.createdAt())).reversed());
        return rows;
    }
}
