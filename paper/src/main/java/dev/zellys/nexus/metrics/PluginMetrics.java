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
package dev.zellys.nexus.metrics;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.config.NexusConfig;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.SimpleBarChart;
import org.bstats.charts.SimplePie;
import org.jetbrains.annotations.NotNull;

public final class PluginMetrics {
    public static final int PLUGIN_ID = 31729;
    static final List<String> INTEGRATIONS = List.of(
        "LuckPerms", "PlaceholderAPI", "Vault", "floodgate", "Geyser-Spigot", "Multiverse-Core",
        "DiscordSRV", "Citizens", "ZellysGuard", "BlockProtReloaded"
    );

    private PluginMetrics() {}

    public static void start(@NotNull ZellysNexus plugin) {
        if (!dev.zellys.nexus.network.NetworkCall.METRICS.enabled(plugin)) {
            return;
        }
        Predicate<String> enabled = plugin.getServer().getPluginManager()::isPluginEnabled;
        Metrics metrics = new Metrics(plugin, PLUGIN_ID);
        metrics.addCustomChart(new SimplePie("language", () -> plugin.config().language().toLowerCase(Locale.ROOT)));
        metrics.addCustomChart(new SimplePie("ui_mode", () -> plugin.config().useDialogs() ? "dialogs" : "commands"));
        metrics.addCustomChart(new SimplePie("bedrock_support", () -> bedrock(enabled.test("floodgate"), plugin.config().bedrockForms())));
        metrics.addCustomChart(new SimplePie("build_channel", () -> buildChannel(plugin.getPluginMeta().getVersion())));
        metrics.addCustomChart(new SimplePie("economy", () -> plugin.config().isModuleEnabled("economy") ? "on" : "off"));
        metrics.addCustomChart(new SimpleBarChart("modules", () -> present(NexusConfig.MODULE_IDS, plugin.config()::isModuleEnabled)));
        metrics.addCustomChart(new SimpleBarChart("integrations", () -> present(INTEGRATIONS, enabled)));
    }

    static @NotNull String buildChannel(@NotNull String version) {
        int dash = version.indexOf('-');
        return dash < 0 ? "stable" : version.substring(dash + 1).toLowerCase(Locale.ROOT);
    }

    static @NotNull String bedrock(boolean floodgate, boolean formsEnabled) {
        if (!floodgate) {
            return "no floodgate";
        }
        return formsEnabled ? "forms" : "forms off";
    }

    static @NotNull Map<String, Integer> present(@NotNull List<String> ids, @NotNull Predicate<String> active) {
        Map<String, Integer> map = new HashMap<>();
        for (String id : ids) {
            if (active.test(id)) {
                map.put(id, 1);
            }
        }
        return map;
    }
}
