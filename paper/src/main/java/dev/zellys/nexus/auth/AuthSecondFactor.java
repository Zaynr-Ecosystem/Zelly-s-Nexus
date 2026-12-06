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
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * TOTP and PIN of an account. {@link AuthService} calls these from its own synchronized methods, so every
 * change still happens under the one service lock.
 */
final class AuthSecondFactor {
    private final AuthService service;
    private final Map<UUID, String> pendingTotp = new HashMap<>();

    AuthSecondFactor(AuthService service) {
        this.service = service;
    }

    void clearPending(UUID uuid) {
        pendingTotp.remove(uuid);
    }

    String setupTotp(UUID uuid) {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[20];
        random.nextBytes(bytes);
        String secret = TotpCodec.encodeBase32(bytes);
        pendingTotp.put(uuid, secret);
        return secret;
    }

    boolean confirmTotp(UUID uuid, String code) {
        String secret = pendingTotp.get(uuid);
        long step = secret == null ? -1 : service.totpStep(secret, code);
        if (step >= 0) {
            Map<String, Object> data = service.users.get(uuid.toString());
            if (data != null) {
                data.put("totp", service.seal(secret));
                data.put("totp_last", step);
                pendingTotp.remove(uuid);
                service.persist();
                return true;
            }
        }
        return false;
    }

    /** Turns TOTP off after checking the current password. */
    AuthResult disableTotp(UUID uuid, String ip, String password) {
        AuthResult check = service.checkPassword(uuid, ip, password);
        if (check == AuthResult.OK) {
            service.users.get(uuid.toString()).remove("totp");
            service.users.get(uuid.toString()).remove("totp_last");
            service.persist();
        }
        return check;
    }

    boolean requiresTotp(UUID uuid) {
        Map<String, Object> data = service.users.get(uuid.toString());
        return data != null && data.get("totp") instanceof String;
    }

    boolean requiresPin(UUID uuid) {
        Map<String, Object> data = service.users.get(uuid.toString());
        return data != null && data.get("pin") instanceof String;
    }

    /** Sets the PIN: digits only, length from the config. */
    AuthResult setPin(UUID uuid, String pin) {
        Map<String, Object> data = service.users.get(uuid.toString());
        if (data == null) {
            return AuthResult.NOT_REGISTERED;
        }
        if (pin == null || !pin.matches("[0-9]{" + service.pinMinLength() + "," + service.pinMaxLength() + "}")) {
            return AuthResult.PIN_FORMAT;
        }
        data.put("pin", BCrypt.withDefaults().hashToString(10, pin.toCharArray()));
        service.persist();
        return AuthResult.OK;
    }

    boolean verifyPin(UUID uuid, String pin) {
        String ip = service.lastIp.get(uuid);
        AuthSecurity.LockStatus lock = service.security.checkLock(uuid, ip);
        if (lock.locked()) {
            return false;
        }
        Map<String, Object> data = service.users.get(uuid.toString());
        if (data != null && data.get("pin") instanceof String hash) {
            boolean ok = BCrypt.verifyer().verify(pin.toCharArray(), hash.toCharArray()).verified;
            if (!ok) {
                service.security.recordFailure(uuid, ip);
            } else {
                service.security.reset(uuid, ip);
            }
            return ok;
        }
        return false;
    }

    /** Removes the PIN after checking the current password. */
    AuthResult resetPin(UUID uuid, String ip, String password) {
        AuthResult check = service.checkPassword(uuid, ip, password);
        if (check == AuthResult.OK) {
            service.users.get(uuid.toString()).remove("pin");
            service.persist();
        }
        return check;
    }
}
