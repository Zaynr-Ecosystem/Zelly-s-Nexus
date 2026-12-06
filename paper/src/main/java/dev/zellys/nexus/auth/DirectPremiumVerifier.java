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
        try {
            return PacketEventsDirectVerifier.create(server, sink);
        } catch (Throwable error) {
            sink.accept("Direct premium verifier could not be initialized ("
                    + error.getClass().getSimpleName() + "); falling back to password authentication.");
            return disabled(sink);
        }
    }
}
