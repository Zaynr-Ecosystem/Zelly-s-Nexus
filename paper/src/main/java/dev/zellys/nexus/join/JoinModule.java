/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.join;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.config.ModulePaths;

public final class JoinModule {
    private static volatile JoinService currentService;

    private JoinModule() {
    }

    public static JoinService service() {
        return currentService;
    }

    public static long enable(ZellysNexus plugin, NexusConfig.JoinSettings settings) {
        return enable(plugin, plugin != null ? plugin.znCommand() : null, settings);
    }

    public static long enable(ZellysNexus plugin, dev.zellys.nexus.command.ZnRootCommand znCommand, NexusConfig.JoinSettings settings) {
        long start = System.nanoTime();
        JoinStats stats = new JoinStats(ModulePaths.resolveDataFile(plugin.getDataFolder().toPath(), "join", "join-stats.yml"));
        JoinService service = new JoinService(plugin, settings, stats);
        currentService = service;
        plugin.registerEvents("join", new JoinListener(service));
        if (znCommand != null) {
            JoinSubcommand cmd = new JoinSubcommand(plugin, service);
            znCommand.registerHandler("join", null, cmd);
        }
        return (System.nanoTime() - start) / 1_000_000;
    }
}
