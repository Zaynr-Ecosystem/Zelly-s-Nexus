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
package dev.zellys.nexus.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CredentialLogFilterTest {
    private static final String ISSUED = "Steve issued server command: ";

    @Test
    void masksEveryAuthRootAlias() {
        for (String root : new String[] {"login", "l", "register", "reg", "changepassword", "changepw", "unregister", "email", "pin", "totp", "otp"}) {
            assertEquals(ISSUED + "/" + root + " ***", CredentialLogFilter.mask(ISSUED + "/" + root + " hunter2 hunter2"), root);
        }
        assertEquals(ISSUED + "/LOGIN ***", CredentialLogFilter.mask(ISSUED + "/LOGIN hunter2"));
        assertEquals(ISSUED + "/zellysnexus:login ***", CredentialLogFilter.mask(ISSUED + "/zellysnexus:login hunter2"));
    }

    @Test
    void masksAuthSubcommandsUnderZnAndAuth() {
        for (String sub : new String[] {"login", "register", "changepassword", "unregister", "email", "pin", "totp", "otp"}) {
            assertEquals(ISSUED + "/zn auth " + sub + " ***", CredentialLogFilter.mask(ISSUED + "/zn auth " + sub + " old new"), sub);
            assertEquals(ISSUED + "/zn a " + sub + " ***", CredentialLogFilter.mask(ISSUED + "/zn a " + sub + " old new"), sub);
            assertEquals(ISSUED + "/auth " + sub + " ***", CredentialLogFilter.mask(ISSUED + "/auth " + sub + " old new"), sub);
        }
        assertEquals(ISSUED + "/zn auth email ***", CredentialLogFilter.mask(ISSUED + "/zn auth email recover 123456 newPassword"));
    }

    @Test
    void leavesEverythingElseUntouched() {
        for (String command : new String[] {"/spawn", "/zn toolkit home base", "/zn auth logout", "/zn auth", "/login", "/logout", "/zn clans create login", "/msg Alex login secret"}) {
            assertEquals(ISSUED + command, CredentialLogFilter.mask(ISSUED + command), command);
        }
        assertEquals("Server started", CredentialLogFilter.mask("Server started"));
    }

    @Test
    void maskingIsStable() {
        String once = CredentialLogFilter.mask(ISSUED + "/zn auth login hunter2");
        assertEquals(once, CredentialLogFilter.mask(once));
    }
}
