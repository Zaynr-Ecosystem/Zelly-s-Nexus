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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.configuration.file.YamlConfiguration;

public final class PremiumVerifier {
    public enum Status {
        VERIFIED,
        NOT_VERIFIED,
        UNKNOWN
    }

    public record Result(Status status, String detail) {
        public static Result verified(String detail) {
            return new Result(Status.VERIFIED, detail);
        }

        public static Result notVerified(String detail) {
            return new Result(Status.NOT_VERIFIED, detail);
        }

        public static Result unknown(String detail) {
            return new Result(Status.UNKNOWN, detail);
        }

        public boolean verified() {
            return status == Status.VERIFIED;
        }
    }

    private volatile boolean proxyTrust;
    private volatile boolean directVerification;
    private final boolean proxyOnlineMode;
    private final DirectPremiumVerifier directVerifier;

    public PremiumVerifier(Path paperGlobalConfig, boolean proxyTrust, boolean directVerification,
                           DirectPremiumVerifier directVerifier, Consumer<String> warnings) {
        this(proxyTrust, directVerification, readProxyOnlineMode(paperGlobalConfig, warnings), directVerifier);
    }

    public PremiumVerifier(boolean proxyTrust, boolean directVerification, boolean proxyOnlineMode,
                           DirectPremiumVerifier directVerifier) {
        this.proxyTrust = proxyTrust;
        this.directVerification = directVerification;
        this.proxyOnlineMode = proxyOnlineMode;
        this.directVerifier = directVerifier != null
                ? directVerifier
                : DirectPremiumVerifier.disabled(message -> {
                });
    }

    public void update(boolean trustProxy, boolean verifyDirectly) {
        this.proxyTrust = trustProxy;
        this.directVerification = verifyDirectly;
    }

    public boolean directVerificationEnabled() {
        return directVerification;
    }

    public static PremiumVerifier disabled() {
        return new PremiumVerifier(false, false, false, DirectPremiumVerifier.disabled(message -> {
        }));
    }

    public boolean proxyOnlineMode() {
        return proxyOnlineMode;
    }

    public DirectPremiumVerifier directVerifier() {
        return directVerifier;
    }

    public boolean verificationPathActive(boolean serverOnlineMode) {
        return serverOnlineMode || (proxyTrust && proxyOnlineMode) || (directVerification && directVerifier.isAvailable());
    }

    public Result verify(UUID uuid, String name, boolean serverOnlineMode) {
        if (serverOnlineMode) {
            return Result.verified("online-mode server");
        }
        if (uuid == null || name == null || name.isBlank()) {
            return Result.notVerified("missing player identity");
        }
        if (proxyTrust && proxyOnlineMode) {
            if (uuid.version() == 4 && !uuid.equals(AuthService.offlineUuid(name))) {
                return Result.verified("online-mode proxy forwarded a premium uuid");
            }
            return Result.notVerified("online-mode proxy did not forward a premium uuid");
        }
        if (directVerification) {
            return directVerifier.verify(uuid, name);
        }
        return Result.notVerified("no online-mode proxy or direct verifier");
    }

    private static boolean readProxyOnlineMode(Path path, Consumer<String> warnings) {
        if (path == null || !Files.isRegularFile(path)) {
            return false;
        }
        try {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(path.toFile());
            boolean velocity = config.getBoolean("proxies.velocity.enabled", false)
                    && config.getBoolean("proxies.velocity.online-mode", false);
            boolean bungee = config.getBoolean("proxies.bungee-cord.online-mode", false);
            return velocity || bungee;
        } catch (Throwable error) {
            if (warnings != null) {
                warnings.accept("Could not read " + path + ": " + error.getClass().getSimpleName());
            }
            return false;
        }
    }
}
