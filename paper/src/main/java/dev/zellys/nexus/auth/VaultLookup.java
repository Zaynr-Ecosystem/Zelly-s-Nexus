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

import dev.zellys.nexus.integration.PublicReflect;
import java.lang.reflect.Method;
import java.util.function.BiFunction;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;

/** Offline permission lookup through a Vault permission provider, read by reflection so Vault stays optional. */
final class VaultLookup {
    private VaultLookup() {
    }

    /** The lookup, or null when no Vault provider is registered. */
    static BiFunction<OfflinePlayer, String, Boolean> of(Server server) {
        if (server == null || server.getServicesManager() == null) {
            return null;
        }
        try {
            Class<?> type = Class.forName(dev.zellys.nexus.integration.ReflectionRegistry.VAULT_PERMISSION);
            Object registration = server.getServicesManager().getRegistration((Class<Object>) type);
            if (registration == null) {
                return null;
            }
            Object provider = PublicReflect.method(registration.getClass(), "getProvider").invoke(registration);
            Method playerHas = type.getMethod("playerHas", String.class, OfflinePlayer.class, String.class);
            return (player, node) -> {
                try {
                    return (Boolean) playerHas.invoke(provider, (String) null, player, node);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    return null;
                }
            };
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }
}
