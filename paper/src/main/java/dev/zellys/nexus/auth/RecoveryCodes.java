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
import java.security.SecureRandom;
import java.util.Locale;

/** Recovery and admin-reset codes: generating, showing, normalising and checking them. */
final class RecoveryCodes {
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final String DUMMY_HASH = BCrypt.withDefaults().hashToString(10, "dummy-code".toCharArray());
    private static final SecureRandom RANDOM = new SecureRandom();

    private RecoveryCodes() {
    }

    static String generate(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
        }
        return sb.toString();
    }

    /** Groups a code as XXXX-XXXX-XXXX-XXXX for display. */
    static String format(String code) {
        return code.replaceAll("(.{4})(?=.)", "$1-");
    }

    /** Drops dashes and spaces and upper-cases what the player typed. */
    static String normalize(String code) {
        return code == null ? "" : code.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }

    /** Always runs one bcrypt check, so a missing code takes as long as a wrong one. */
    static boolean matches(String normalized, Object hash) {
        boolean present = hash instanceof String && !normalized.isEmpty();
        String against = present ? (String) hash : DUMMY_HASH;
        boolean verified = BCrypt.verifyer().verify(normalized.toCharArray(), against.toCharArray()).verified;
        return present && verified;
    }
}
