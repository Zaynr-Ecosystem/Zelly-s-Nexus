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
package dev.zellys.nexus.boot;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.boot.BootLine;
import dev.zellys.nexus.common.boot.BootPrinter;
import dev.zellys.nexus.common.boot.BootReport;
import dev.zellys.nexus.common.boot.NetworkTable;
import dev.zellys.nexus.network.NetworkReport;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;

/**
 * Prints the one ordered boot block once the server has finished loading: Nexus logo and versions, integrations, the
 * modules of Nexus and of the other Zaynr plugins, one outgoing-calls table, then the first-start guide.
 */
public final class BootBlock implements Listener {
    private final ZellysNexus plugin;
    private final BootReport report;
    private final Supplier<List<BootReport.EcosystemPlugin>> plugins;

    /** {@code plugins} is read when the server has loaded, so a plugin enabled after Nexus is listed as found. */
    public BootBlock(ZellysNexus plugin, BootReport report, Supplier<List<BootReport.EcosystemPlugin>> plugins) {
        this.plugin = plugin;
        this.report = report;
        this.plugins = plugins;
    }

    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        if (event.getType() == ServerLoadEvent.LoadType.STARTUP) {
            print();
        }
    }

    private void print() {
        ConsoleCommandSender console = plugin.getServer().getConsoleSender();
        Map<String, Map<String, List<String>>> others = EcosystemBoot.collect(plugin.getServer(), plugin);
        PaperBoot.send(console, BootPrinter.renderBoot(report, plugins.get(), plugin.translator()));
        others.forEach((name, data) -> PaperBoot.sendLegacy(console, data.getOrDefault(EcosystemBoot.SECTION, List.of())));
        PaperBoot.send(console, NetworkTable.render(rows(others), plugin.translator()));
        SetupNotice.printBanner(plugin);
    }

    private List<NetworkTable.Row> rows(Map<String, Map<String, List<String>>> others) {
        List<NetworkTable.Row> rows = new ArrayList<>(NetworkReport.rows(plugin));
        others.forEach((name, data) -> rows.addAll(NetworkTable.parse(tag(name), data.getOrDefault(EcosystemBoot.NETWORK, List.of()))));
        return rows;
    }

    static String tag(String pluginName) {
        return switch (pluginName) {
            case "ZellysGuard" -> "Guard";
            case "ZellysNexus" -> "Nexus";
            default -> "BPR";
        };
    }
}
