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

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Nexus reflects into the Guard API, so its plugin descriptor must put Guard on its class path (load AFTER: Guard loads after Nexus). */
class GuardClasspathDeclarationTest {

    @Test
    void guardIsDeclaredWithJoinClasspathAndLoadAfter() throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("paper-plugin.yml")) {
            String yml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(yml.contains("ZellysGuard:\n      load: AFTER\n      required: false\n      join-classpath: true"),
                    "paper-plugin.yml must declare ZellysGuard with load AFTER and join-classpath true");
        }
    }
}
