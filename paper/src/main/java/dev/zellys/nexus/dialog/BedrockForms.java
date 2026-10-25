/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.dialog;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class BedrockForms {
    private BedrockForms() {}

    public static boolean isBedrockPlayer(Player player) {
        if (!Bukkit.getPluginManager().isPluginEnabled("Floodgate") && !Bukkit.getPluginManager().isPluginEnabled("floodgate")) {
            return false;
        }
        try {
            Class<?> floodgateApiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object api = floodgateApiClass.getMethod("getInstance").invoke(null);
            return (boolean) api.getClass().getMethod("isFloodgatePlayer", java.util.UUID.class).invoke(api, player.getUniqueId());
        } catch (Throwable ignored) {
            return false;
        }
    }
}
