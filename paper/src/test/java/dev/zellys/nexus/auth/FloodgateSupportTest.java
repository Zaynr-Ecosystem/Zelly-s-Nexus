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

import dev.zellys.nexus.common.store.YamlStore;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public final class FloodgateSupportTest {
    private static final String IP = "10.0.3.1";

    @TempDir
    private Path workDir;

    @Test
    void identifiesFloodgatePlayer() {
        UUID connection = UUID.randomUUID();
        UUID correct = UUID.randomUUID();
        FloodgateSupport support = support(connection, correct, "BedrockUser", true);

        Optional<FloodgateSupport.BedrockIdentity> identity = support.identify(connection);
        assertTrue(identity.isPresent());
        assertEquals(correct, identity.get().correctUniqueId());
        assertEquals("BedrockUser", identity.get().correctUsername());
        assertTrue(identity.get().linked());
        assertEquals(".", identity.get().prefix());
        assertTrue(support.isFloodgateId(connection));
        assertFalse(support.isFloodgateId(correct));
    }

    @Test
    void linkedAccountAutoLogsInOnlyWhenAllowed() {
        UUID connection = UUID.randomUUID();
        UUID correct = UUID.randomUUID();
        FloodgateSupport support = support(connection, correct, "BedrockUser", true);
        AuthService service = new AuthService(new YamlStore(workDir.resolve("auth.yml")));

        assertFalse(AuthListener.autoLoginBedrock(service, support, connection, IP, true, false));
        assertFalse(service.isAuthed(connection, IP));

        assertTrue(AuthListener.autoLoginBedrock(service, support, connection, IP, true, true));
        assertTrue(service.hasAccount(correct));
        assertEquals("bedrock", service.accountMode(correct));
        assertTrue(service.isAuthed(correct, IP));
        assertTrue(service.isAuthed(connection, IP));
    }

    @Test
    void unlinkedAccountAutoLogsInWithLinkedSettingOff() {
        UUID connection = UUID.randomUUID();
        UUID correct = UUID.randomUUID();
        FloodgateSupport support = support(connection, correct, "BedrockUser", false);
        AuthService service = new AuthService(new YamlStore(workDir.resolve("auth.yml")));

        assertTrue(AuthListener.autoLoginBedrock(service, support, connection, IP, true, false));
        assertTrue(service.isAuthed(connection, IP));
    }

    @Test
    void autoLoginSettingOffLeavesPlayerUnauthenticated() {
        UUID connection = UUID.randomUUID();
        UUID correct = UUID.randomUUID();
        FloodgateSupport support = support(connection, correct, "BedrockUser", false);
        AuthService service = new AuthService(new YamlStore(workDir.resolve("auth.yml")));

        assertFalse(AuthListener.autoLoginBedrock(service, support, connection, IP, false, true));
        assertFalse(service.isAuthed(connection, IP));
        assertFalse(service.hasAccount(correct));
    }

    @Test
    void unavailableSupportDoesNothing() {
        FloodgateSupport support = new FloodgateSupport(false, null, message -> {
        });
        assertFalse(support.available());
        assertTrue(support.identify(UUID.randomUUID()).isEmpty());
        assertFalse(support.isFloodgateId(UUID.randomUUID()));
    }

    @Test
    void bridgeFailureIsReportedOnce() {
        AtomicInteger warnings = new AtomicInteger();
        FloodgateSupport.Bridge bridge = new FloodgateSupport.Bridge() {
            @Override
            public boolean isFloodgatePlayer(UUID uuid) {
                throw new IllegalStateException("bridge failed");
            }

            @Override
            public boolean isFloodgateId(UUID uuid) {
                throw new IllegalStateException("bridge failed");
            }

            @Override
            public FloodgateSupport.BedrockIdentity player(UUID uuid) {
                throw new IllegalStateException("bridge failed");
            }
        };
        FloodgateSupport support = new FloodgateSupport(true, bridge, message -> warnings.incrementAndGet());
        assertTrue(support.identify(UUID.randomUUID()).isEmpty());
        assertTrue(support.identify(UUID.randomUUID()).isEmpty());
        assertEquals(1, warnings.get());
    }

    private static FloodgateSupport support(UUID connection, UUID correct, String name, boolean linked) {
        FloodgateSupport.Bridge bridge = new FloodgateSupport.Bridge() {
            @Override
            public boolean isFloodgatePlayer(UUID uuid) {
                return connection.equals(uuid);
            }

            @Override
            public boolean isFloodgateId(UUID uuid) {
                return connection.equals(uuid);
            }

            @Override
            public FloodgateSupport.BedrockIdentity player(UUID uuid) {
                return connection.equals(uuid)
                        ? new FloodgateSupport.BedrockIdentity(correct, name, linked, ".")
                        : null;
            }
        };
        return new FloodgateSupport(true, bridge, message -> {
        });
    }
}
