/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.auth;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import org.bukkit.Server;

public interface DirectPremiumVerifier {
    PremiumVerifier.Result verify(UUID uuid, String name);

    default boolean isAvailable() {
        return false;
    }

    static DirectPremiumVerifier disabled(Consumer<String> logger) {
        Consumer<String> sink = logger != null ? logger : message -> {
        };
        return new DirectPremiumVerifier() {
            private final AtomicBoolean warned = new AtomicBoolean();

            @Override
            public PremiumVerifier.Result verify(UUID uuid, String name) {
                if (warned.compareAndSet(false, true)) {
                    sink.accept("Direct premium verification is not available; falling back to password authentication.");
                }
                return PremiumVerifier.Result.notVerified("direct verification unavailable (fallback to password)");
            }

            @Override
            public boolean isAvailable() {
                return false;
            }
        };
    }

    static DirectPremiumVerifier detect(Server server, Consumer<String> logger) {
        Consumer<String> sink = logger != null ? logger : message -> {
        };
        if (server == null) {
            return disabled(sink);
        }
        boolean packetEventsEnabled = false;
        try {
            packetEventsEnabled = server.getPluginManager().isPluginEnabled("packetevents");
        } catch (Throwable ignored) {
        }

        if (!packetEventsEnabled) {
            return disabled(sink);
        }

        try {
            return PacketEventsDirectVerifier.create(server, sink);
        } catch (Throwable error) {
            sink.accept("PacketEvents is present but could not be initialized for direct premium verification ("
                    + error.getClass().getSimpleName() + "); falling back to password authentication.");
            return disabled(sink);
        }
    }
}
