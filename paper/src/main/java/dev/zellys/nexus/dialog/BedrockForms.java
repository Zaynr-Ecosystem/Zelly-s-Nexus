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
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class BedrockForms {
    private BedrockForms() {}

    public static boolean isBedrockPlayer(Player player) {
        if (!Bukkit.getPluginManager().isPluginEnabled("Floodgate") && !Bukkit.getPluginManager().isPluginEnabled("floodgate")) {
            return false;
        }
        try {
            Class<?> floodgateApiClass = Class.forName(dev.zellys.nexus.integration.ReflectionRegistry.FLOODGATE_API);
            Object api = floodgateApiClass.getMethod("getInstance").invoke(null);
            return (boolean) PublicReflect.method(api.getClass(), "isFloodgatePlayer", java.util.UUID.class).invoke(api, player.getUniqueId());
        } catch (Throwable ignored) {
            return false;
        }
    }
}
