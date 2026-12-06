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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** UPD-1: a missing server class or method is reported, never thrown, so the Paper boot gate can fail on it. */
class ReflectionProblemsTest {
    @Test
    void unavailableVerifierHasNothingToCheck() {
        assertTrue(new PacketEventsDirectVerifier(false, null).reflectionProblems().isEmpty());
    }

    @Test
    void missingServerClassesAreReported() {
        // The unit-test classpath has no server internals, so every reflected class is missing.
        var problems = new PacketEventsDirectVerifier(true, null).reflectionProblems();
        assertEquals(1, problems.size());
        assertFalse(problems.getFirst().isBlank());
        assertTrue(problems.getFirst().startsWith("auth.login-bridge"));
    }
}
