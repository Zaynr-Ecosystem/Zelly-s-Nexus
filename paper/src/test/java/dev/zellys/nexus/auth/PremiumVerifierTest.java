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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public final class PremiumVerifierTest {
    @TempDir
    private Path workDir;

    @Test
    void onlineModeServerVerifiesEveryPlayer() {
        PremiumVerifier verifier = new PremiumVerifier(false, false, false,
                DirectPremiumVerifier.disabled(message -> {
                }));
        assertTrue(verifier.verify(AuthService.offlineUuid("Notch"), "Notch", true).verified());
        assertTrue(verifier.verificationPathActive(true));
    }

    @Test
    void velocityOnlineModeVerifiesForwardedUuid() throws Exception {
        Path config = workDir.resolve("paper-global.yml");
        Files.writeString(config, "proxies:\n"
                + "  velocity:\n"
                + "    enabled: true\n"
                + "    online-mode: true\n");
        PremiumVerifier verifier = new PremiumVerifier(config, true, false,
                DirectPremiumVerifier.disabled(message -> {
                }), message -> {
                });
        assertTrue(verifier.proxyOnlineMode());
        assertTrue(verifier.verificationPathActive(false));
        assertTrue(verifier.verify(UUID.randomUUID(), "Notch", false).verified());
    }

    @Test
    void bungeeOnlineModeVerifiesForwardedUuid() throws Exception {
        Path config = workDir.resolve("paper-global.yml");
        Files.writeString(config, "proxies:\n"
                + "  bungee-cord:\n"
                + "    online-mode: true\n");
        PremiumVerifier verifier = new PremiumVerifier(config, true, false,
                DirectPremiumVerifier.disabled(message -> {
                }), message -> {
                });
        assertTrue(verifier.verify(UUID.randomUUID(), "Notch", false).verified());
    }

    @Test
    void proxyOnlineModeDisabledDoesNotVerify() throws Exception {
        Path config = workDir.resolve("paper-global.yml");
        Files.writeString(config, "proxies:\n"
                + "  velocity:\n"
                + "    enabled: true\n"
                + "    online-mode: false\n");
        PremiumVerifier verifier = new PremiumVerifier(config, true, false,
                DirectPremiumVerifier.disabled(message -> {
                }), message -> {
                });
        assertFalse(verifier.proxyOnlineMode());
        assertFalse(verifier.verify(UUID.randomUUID(), "Notch", false).verified());
    }

    @Test
    void proxyTrustCanBeDisabled() throws Exception {
        Path config = workDir.resolve("paper-global.yml");
        Files.writeString(config, "proxies:\n"
                + "  velocity:\n"
                + "    enabled: true\n"
                + "    online-mode: true\n");
        PremiumVerifier verifier = new PremiumVerifier(config, false, false,
                DirectPremiumVerifier.disabled(message -> {
                }), message -> {
                });
        assertFalse(verifier.verificationPathActive(false));
        assertFalse(verifier.verify(UUID.randomUUID(), "Notch", false).verified());
    }

    @Test
    void offlineUuidIsNeverVerifiedByProxy() throws Exception {
        Path config = workDir.resolve("paper-global.yml");
        Files.writeString(config, "proxies:\n"
                + "  velocity:\n"
                + "    enabled: true\n"
                + "    online-mode: true\n");
        PremiumVerifier verifier = new PremiumVerifier(config, true, false,
                DirectPremiumVerifier.disabled(message -> {
                }), message -> {
                });
        UUID offline = AuthService.offlineUuid("Notch");
        assertFalse(verifier.verify(offline, "Notch", false).verified());
    }

    @Test
    void disabledDirectVerifierLogsOnceAndNeverVerifies() {
        AtomicInteger warnings = new AtomicInteger();
        PremiumVerifier verifier = new PremiumVerifier(false, true, false,
                DirectPremiumVerifier.disabled(message -> warnings.incrementAndGet()));
        UUID id = UUID.randomUUID();
        assertFalse(verifier.verify(id, "Notch", false).verified());
        assertFalse(verifier.verify(id, "Notch", false).verified());
        assertEquals(1, warnings.get());
        assertFalse(verifier.verificationPathActive(false));
    }

    @Test
    void packetEventsVerifierVerifiesSessionWhenRecorded() {
        PacketEventsDirectVerifier direct = new PacketEventsDirectVerifier(true, message -> {
        });
        UUID premiumUuid = UUID.randomUUID();
        direct.recordVerifiedSession(premiumUuid, "Alex", "handshake ok");

        PremiumVerifier verifier = new PremiumVerifier(false, true, false, direct);
        assertTrue(verifier.verificationPathActive(false));
        assertTrue(verifier.verify(premiumUuid, "Alex", false).verified());
    }

    @Test
    void packetEventsVerifierFallsBackWhenSessionNotRecorded() {
        PacketEventsDirectVerifier direct = new PacketEventsDirectVerifier(true, message -> {
        });
        PremiumVerifier verifier = new PremiumVerifier(false, true, false, direct);
        UUID random = UUID.randomUUID();
        assertFalse(verifier.verify(random, "CrackedUser", false).verified());
    }

    @Test
    void packetEventsVerifierFallsBackWhenUnavailable() {
        PacketEventsDirectVerifier direct = new PacketEventsDirectVerifier(false, message -> {
        });
        PremiumVerifier verifier = new PremiumVerifier(false, true, false, direct);
        assertFalse(verifier.verificationPathActive(false));
        UUID random = UUID.randomUUID();
        direct.recordVerifiedSession(random, "Alex", "handshake ok");
        assertFalse(verifier.verify(random, "Alex", false).verified());
    }

    @Test
    void packetEventsSessionCanBeCleared() {
        PacketEventsDirectVerifier direct = new PacketEventsDirectVerifier(true, message -> {
        });
        UUID premiumUuid = UUID.randomUUID();
        direct.recordVerifiedSession(premiumUuid, "Alex", "handshake ok");

        PremiumVerifier verifier = new PremiumVerifier(false, true, false, direct);
        assertTrue(verifier.verify(premiumUuid, "Alex", false).verified());

        direct.clearSession(premiumUuid);
        assertFalse(verifier.verify(premiumUuid, "Alex", false).verified());
    }
}
