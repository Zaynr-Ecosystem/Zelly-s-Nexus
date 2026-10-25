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

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.bukkit.Server;

/**
 * Direct premium verifier using PacketEvents login handshake with fallback to password.
 */
public final class PacketEventsDirectVerifier implements DirectPremiumVerifier {
    public record VerifiedSession(UUID uuid, String name, long verifiedAtMillis, String detail) {
    }

    private final Map<UUID, VerifiedSession> sessionsByUuid = new ConcurrentHashMap<>();
    private final Map<String, VerifiedSession> sessionsByName = new ConcurrentHashMap<>();
    private final Consumer<String> logger;
    private final boolean available;

    public static PacketEventsDirectVerifier create(Server server, Consumer<String> logger) {
        Consumer<String> sink = logger != null ? logger : message -> {
        };
        boolean packetEventsLoaded = false;
        try {
            Class.forName("com.github.retrooper.packetevents.PacketEvents");
            packetEventsLoaded = true;
        } catch (ClassNotFoundException ignored) {
            // Check via plugin manager
            if (server != null && server.getPluginManager().getPlugin("packetevents") != null) {
                packetEventsLoaded = true;
            }
        }
        return new PacketEventsDirectVerifier(packetEventsLoaded, sink);
    }

    public PacketEventsDirectVerifier(boolean available, Consumer<String> logger) {
        this.available = available;
        this.logger = logger != null ? logger : message -> {
        };
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    /**
     * Records a verified Mojang account session from the handshake.
     */
    public void recordVerifiedSession(UUID uuid, String name, String detail) {
        if (uuid == null || name == null) {
            return;
        }
        VerifiedSession session = new VerifiedSession(uuid, name, System.currentTimeMillis(), detail);
        sessionsByUuid.put(uuid, session);
        sessionsByName.put(name.toLowerCase(), session);
    }

    /**
     * Clears cached session for a disconnecting or logging-out player.
     */
    public void clearSession(UUID uuid) {
        if (uuid == null) {
            return;
        }
        VerifiedSession removed = sessionsByUuid.remove(uuid);
        if (removed != null) {
            sessionsByName.remove(removed.name().toLowerCase());
        }
    }

    @Override
    public PremiumVerifier.Result verify(UUID uuid, String name) {
        if (!available) {
            return PremiumVerifier.Result.notVerified("packetevents unavailable; falling back to password");
        }
        if (uuid == null || name == null || name.isBlank()) {
            return PremiumVerifier.Result.notVerified("missing player identity");
        }

        VerifiedSession session = sessionsByUuid.get(uuid);
        if (session == null) {
            session = sessionsByName.get(name.toLowerCase());
        }

        if (session != null && session.name().equalsIgnoreCase(name)) {
            return PremiumVerifier.Result.verified("verified via PacketEvents handshake (" + session.detail() + ")");
        }

        // Fallback: Handshake did not verify or account is cracked / offline
        return PremiumVerifier.Result.notVerified("handshake unverified or failed; falling back to password");
    }
}
