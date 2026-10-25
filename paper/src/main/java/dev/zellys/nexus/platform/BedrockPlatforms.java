/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.platform;

import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class BedrockPlatforms {
    private static final String FLOODGATE_PLUGIN = "floodgate";
    private static final String FLOODGATE_IMPLEMENTATION =
        "dev.zellys.nexus.platform.FloodgateBedrockPlatform";

    private static volatile @Nullable BedrockPlatform instance;

    private BedrockPlatforms() {
    }

    public static @NotNull BedrockPlatform load(@NotNull Plugin plugin) {
        BedrockPlatform current = instance;
        if (current != null) {
            return current;
        }
        synchronized (BedrockPlatforms.class) {
            current = instance;
            if (current == null) {
                current = probe(plugin);
                instance = current;
            }
        }
        return current;
    }

    private static @NotNull BedrockPlatform probe(@NotNull Plugin plugin) {
        if (!plugin.getServer().getPluginManager().isPluginEnabled(FLOODGATE_PLUGIN)) {
            return new NoopBedrockPlatform();
        }
        try {
            Class<?> type = Class.forName(FLOODGATE_IMPLEMENTATION);
            return (BedrockPlatform) type.getDeclaredConstructor().newInstance();
        } catch (Throwable ignored) {
            return new NoopBedrockPlatform();
        }
    }
}
