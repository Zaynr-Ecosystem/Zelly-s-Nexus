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

    public static void disable() {
        JoinService current = currentService;
        currentService = null;
        if (current != null && current.stats() != null) {
            current.stats().flush();
        }
    }

    public static long enable(ZellysNexus plugin, NexusConfig.JoinSettings settings) {
        return enable(plugin, plugin != null ? plugin.znCommand() : null, settings);
    }

    public static long enable(ZellysNexus plugin, dev.zellys.nexus.command.ZnRootCommand znCommand, NexusConfig.JoinSettings settings) {
        long start = System.nanoTime();
        JoinStats stats = new JoinStats(ModulePaths.resolveDataFile(plugin.getDataFolder().toPath(), "join", "join-stats.yml"), plugin);
        JoinService service = new JoinService(plugin, settings, stats);
        currentService = service;
        plugin.onPlayerErase("join", person -> stats.forget(person.ids()));
        plugin.onModuleReload("join", () -> service.update(plugin.config().join()));
        plugin.registerEvents("join", new JoinListener(service));
        if (znCommand != null) {
            JoinSubcommand cmd = new JoinSubcommand(plugin, service);
            znCommand.registerHandler("join", null, cmd);
        }
        return (System.nanoTime() - start) / 1_000_000;
    }
}
