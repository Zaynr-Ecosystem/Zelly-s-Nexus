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
package dev.zellys.nexus.integration;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class GuardClaimsTest {
    public record Claim(String name, int locks) {
    }

    @Test
    void addsUpTheLocksOfEveryClaim() throws ReflectiveOperationException {
        assertEquals(Map.of("claims", 2, "locks", 5), GuardClaims.count(List.of(new Claim("a", 2), new Claim("b", 3))));
    }

    @Test
    void reportsNothingWithoutGuard() {
        assertNull(GuardClaims.summary(UUID.randomUUID(), null));
        assertNull(GuardClaims.summary(UUID.randomUUID(), new Object()));
    }
}
