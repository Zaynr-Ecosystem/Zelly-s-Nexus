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
package dev.zellys.nexus.dialog;

import dev.zellys.nexus.integration.PublicReflect;
import java.lang.reflect.Method;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

public final class LegacyClients {
    public static final int FIRST_DIALOG_PROTOCOL = 771;
    private static volatile Method apiGetter;
    private static volatile Method versionGetter;

    private LegacyClients() {
    }

    public static boolean belowDialogs(@NotNull Plugin plugin, @NotNull Player player) {
        if (!plugin.getServer().getPluginManager().isPluginEnabled("ViaVersion")) {
            return false;
        }
        int protocol = protocol(player.getUniqueId());
        return protocol > 0 && protocol < FIRST_DIALOG_PROTOCOL;
    }

    static int protocol(@NotNull UUID id) {
        try {
            if (apiGetter == null) {
                apiGetter = Class.forName(dev.zellys.nexus.integration.ReflectionRegistry.VIA).getMethod("getAPI");
            }
            Object api = apiGetter.invoke(null);
            if (versionGetter == null) {
                versionGetter = PublicReflect.method(api.getClass(), "getPlayerVersion", UUID.class);
            }
            Object value = versionGetter.invoke(api, id);
            return value instanceof Number number ? number.intValue() : -1;
        } catch (ReflectiveOperationException | LinkageError e) {
            return -1;
        }
    }
}
