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
package dev.zellys.nexus.trades;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Nullable;

/** {@code modules/trades/config.yml}. */
public record TradeSettings(double maxDistance, int timeoutSeconds, int confirmDelaySeconds, int requestCooldownSeconds,
        boolean allowMoney, Set<String> blockedItems, List<String> worlds, int logViewLines) {

    public static TradeSettings defaults() {
        return new TradeSettings(10.0, 120, 3, 10, true,
                Set.of("BEDROCK", "BARRIER", "COMMAND_BLOCK", "CHAIN_COMMAND_BLOCK", "REPEATING_COMMAND_BLOCK",
                        "COMMAND_BLOCK_MINECART", "STRUCTURE_BLOCK", "STRUCTURE_VOID", "JIGSAW", "DEBUG_STICK"),
                List.of("*"), 20);
    }

    public static TradeSettings load(@Nullable File file) {
        TradeSettings d = defaults();
        if (file == null || !file.isFile()) {
            return d;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        return new TradeSettings(
                Math.max(0.0, yaml.getDouble("max_distance", d.maxDistance())),
                Math.max(10, yaml.getInt("timeout_seconds", d.timeoutSeconds())),
                Math.max(0, yaml.getInt("confirm_delay_seconds", d.confirmDelaySeconds())),
                Math.max(0, yaml.getInt("request_cooldown_seconds", d.requestCooldownSeconds())),
                yaml.getBoolean("allow_money", d.allowMoney()),
                yaml.isList("blocked_items")
                        ? yaml.getStringList("blocked_items").stream().map(TradeSettings::material).collect(Collectors.toUnmodifiableSet())
                        : d.blockedItems(),
                yaml.isList("worlds") ? List.copyOf(yaml.getStringList("worlds")) : d.worlds(),
                Math.max(1, Math.min(200, yaml.getInt("log_view_lines", d.logViewLines()))));
    }

    private static String material(String raw) {
        return raw.trim().toUpperCase(Locale.ROOT);
    }

    public boolean blocked(String material) {
        return blockedItems.contains(material(material));
    }

    public boolean worldAllowed(String world) {
        return worlds.stream().anyMatch(w -> w.equals("*") || w.equalsIgnoreCase(world));
    }

    /** Why a running trade has to stop, or {@code null}. A {@code max_distance} of 0 means no limit. */
    public TradeSession.@Nullable Cancel interruption(String worldA, String worldB, double distance, long elapsedMillis) {
        if (!worldA.equals(worldB) || !worldAllowed(worldA)) {
            return TradeSession.Cancel.WORLD;
        }
        if (maxDistance > 0 && distance > maxDistance) {
            return TradeSession.Cancel.DISTANCE;
        }
        return elapsedMillis >= timeoutSeconds * 1000L ? TradeSession.Cancel.TIMEOUT : null;
    }
}
