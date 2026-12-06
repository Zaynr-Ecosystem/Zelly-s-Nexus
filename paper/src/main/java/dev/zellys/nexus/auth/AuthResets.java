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

import at.favre.lib.crypto.bcrypt.BCrypt;
import dev.zellys.nexus.auth.AuthService.AuthResult;
import java.util.Map;
import java.util.UUID;

/** Admin-issued temporary codes that let a player set a new password. Called under the {@link AuthService} lock. */
final class AuthResets {
    private final AuthService service;

    AuthResets(AuthService service) {
        this.service = service;
    }

    static void clear(Map<String, Object> data) {
        data.remove("reset_hash");
        data.remove("reset_expires");
        data.remove("reset_actor");
    }

    /** An admin issues a temporary code; nothing changes on the account until the player redeems it. */
    AuthService.CodeResult issueAdminReset(UUID target, String actor) {
        Map<String, Object> data = service.users.get(target.toString());
        if (data == null) {
            return new AuthService.CodeResult(AuthResult.NOT_REGISTERED, null);
        }
        String code = service.newCode();
        data.put("reset_hash", BCrypt.withDefaults().hashToString(10, code.toCharArray()));
        data.put("reset_expires", service.now() + service.adminCodeSeconds);
        data.put("reset_actor", actor);
        service.persist();
        service.addLog(target, "actor:" + actor, "reset_issued");
        service.audit.record(actor, "reset-issue", AuthService.label(target), "OK");
        return new AuthService.CodeResult(AuthResult.OK, AuthService.formatCode(code));
    }

    /** True when an admin code exists for the account and has not run out. */
    boolean hasPendingReset(UUID target) {
        Map<String, Object> data = service.users.get(target.toString());
        return data != null && data.get("reset_hash") instanceof String
                && data.get("reset_expires") instanceof Number n && n.longValue() > service.now();
    }

    boolean cancelAdminReset(UUID target, String actor) {
        Map<String, Object> data = service.users.get(target.toString());
        if (data == null || !(data.get("reset_hash") instanceof String)) {
            service.audit.record(actor, "reset-cancel", AuthService.label(target), "NOTHING_PENDING");
            return false;
        }
        clear(data);
        service.persist();
        service.addLog(target, "actor:" + actor, "reset_cancelled");
        service.audit.record(actor, "reset-cancel", AuthService.label(target), "OK");
        return true;
    }
}
