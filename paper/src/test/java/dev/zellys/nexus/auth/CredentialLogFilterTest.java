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

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CredentialLogFilterTest {
    private static final String ISSUED = "Steve issued server command: ";

    @Test
    void masksEveryAuthRootAlias() {
        for (String root : new String[] {"login", "l", "register", "reg", "changepassword", "changepw", "setpassword", "setpw", "unregister", "email", "pin", "totp", "otp", "recovery"}) {
            assertEquals(ISSUED + "/" + root + " ***", CredentialLogFilter.mask(ISSUED + "/" + root + " hunter2 hunter2"), root);
        }
        assertEquals(ISSUED + "/LOGIN ***", CredentialLogFilter.mask(ISSUED + "/LOGIN hunter2"));
        assertEquals(ISSUED + "/zellysnexus:login ***", CredentialLogFilter.mask(ISSUED + "/zellysnexus:login hunter2"));
    }

    @Test
    void masksAuthSubcommandsUnderZnAndAuth() {
        for (String sub : new String[] {"login", "register", "changepassword", "setpassword", "unregister", "email", "pin", "totp", "otp", "recovery"}) {
            assertEquals(ISSUED + "/zn auth " + sub + " ***", CredentialLogFilter.mask(ISSUED + "/zn auth " + sub + " old new"), sub);
            assertEquals(ISSUED + "/zn a " + sub + " ***", CredentialLogFilter.mask(ISSUED + "/zn a " + sub + " old new"), sub);
            assertEquals(ISSUED + "/auth " + sub + " ***", CredentialLogFilter.mask(ISSUED + "/auth " + sub + " old new"), sub);
        }
        assertEquals(ISSUED + "/zn auth email ***", CredentialLogFilter.mask(ISSUED + "/zn auth email recover 123456 newPassword"));
    }

    @Test
    void masksThePasswordOfMyDataDelete() {
        assertEquals(ISSUED + "/zn mydata delete ***", CredentialLogFilter.mask(ISSUED + "/zn mydata delete hunter2"));
        assertEquals(ISSUED + "/zn mydata export", CredentialLogFilter.mask(ISSUED + "/zn mydata export"));
    }

    @Test
    void masksTheAdminAccessCodeOfResetCommands() {
        for (String sub : new String[] {"reset", "resetcancel", "forcelogin"}) {
            assertEquals(ISSUED + "/zn auth admin " + sub + " Marta ***", CredentialLogFilter.mask(ISSUED + "/zn auth admin " + sub + " Marta 482913"), sub);
            assertEquals(ISSUED + "/zn a admin " + sub + " Marta ***", CredentialLogFilter.mask(ISSUED + "/zn a admin " + sub + " Marta 482913"), sub);
            assertEquals(ISSUED + "/auth admin " + sub + " Marta ***", CredentialLogFilter.mask(ISSUED + "/auth admin " + sub + " Marta 482913"), sub);
        }
    }

    @Test
    void masksTheRecoveryPasswordAndCode() {
        assertEquals(ISSUED + "/zn auth recovery ***", CredentialLogFilter.mask(ISSUED + "/zn auth recovery generate hunter2"));
        assertEquals(ISSUED + "/zn auth recovery ***", CredentialLogFilter.mask(ISSUED + "/zn auth recovery reset ABCD-EFGH-JKLM-NPQR newPass1"));
        assertEquals(ISSUED + "/zn auth totp ***", CredentialLogFilter.mask(ISSUED + "/zn auth totp disable hunter2"));
        assertEquals(ISSUED + "/zn auth pin ***", CredentialLogFilter.mask(ISSUED + "/zn auth pin reset hunter2"));
    }

    @Test
    void doesNotMaskAdminCommandsWithoutACode() {
        for (String command : new String[] {"/zn auth admin reset Marta", "/zn auth admin recovery", "/zn auth admin reload", "/zn auth admin purge 30"}) {
            assertEquals(ISSUED + command, CredentialLogFilter.mask(ISSUED + command), command);
        }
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
