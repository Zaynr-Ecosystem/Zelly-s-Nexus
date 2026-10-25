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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.command.SubcommandHandler;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AuthListenerTest {

    private static final SubcommandHandler NOOP = (source, args) -> {
    };

    @Test
    void everyRegisteredAuthAliasIsOpenBeforeLogin() {
        Set<String> registered = new HashSet<>(AuthModule.rootAliases(NOOP).keySet());
        registered.add("auth");
        Set<String> open = AuthListener.openCommands(registered);
        for (String alias : registered) {
            assertTrue(AuthListener.allowedBeforeLogin(open, "/" + alias + " value"), alias);
        }
        assertTrue(AuthListener.allowedBeforeLogin(open, "/L secret"));
        assertTrue(AuthListener.allowedBeforeLogin(open, "/zn"));
        assertTrue(AuthListener.allowedBeforeLogin(open, "/zn menu"));
        assertTrue(AuthListener.allowedBeforeLogin(open, "/zn auth login secret"));
    }

    @Test
    void everythingElseStaysBlockedBeforeLogin() {
        Set<String> open = AuthListener.openCommands(Set.of("login", "l"));
        assertFalse(AuthListener.allowedBeforeLogin(open, "/register secret"));
        assertFalse(AuthListener.allowedBeforeLogin(open, "/spawn"));
        assertFalse(AuthListener.allowedBeforeLogin(open, "/zn antibot panic on"));
        assertFalse(AuthListener.allowedBeforeLogin(open, "/zn toolkit spawn"));
        assertFalse(AuthListener.allowedBeforeLogin(open, "/loginx"));
    }
}
