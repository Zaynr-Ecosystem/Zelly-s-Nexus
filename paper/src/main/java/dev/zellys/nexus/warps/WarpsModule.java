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
package dev.zellys.nexus.warps;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.ZnRootCommand;
import org.bukkit.permissions.PermissionDefault;

public final class WarpsModule {
    private static volatile WarpHolograms activeHolograms;

    private WarpsModule() {
    }

    public static void disable() {
        WarpHolograms holograms = activeHolograms;
        activeHolograms = null;
        if (holograms != null) {
            holograms.stop();
        }
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand) {
        long start = System.nanoTime();
        WarpsService service = new WarpsService(plugin);
        plugin.setWarpsService(service);
        java.io.File configFile = dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), "warps");
        WarpHolograms holograms = new WarpHolograms(plugin, service, WarpHolograms.Settings.load(configFile));
        activeHolograms = holograms;
        holograms.start(WarpHolograms.Settings.load(configFile));
        plugin.onModuleReload("warps", () -> {
            service.loadConfig();
            holograms.start(WarpHolograms.Settings.load(configFile));
        });
        WarpsSubcommand command = new WarpsSubcommand(plugin, service);

        plugin.permission("zn.warps.use", PermissionDefault.TRUE);
        plugin.permission("zn.warps.bypass.warmup", PermissionDefault.OP);
        plugin.permission("zn.warps.admin", PermissionDefault.OP, "zn.warps.use", "zn.warps.bypass.warmup");

        if (znCommand != null) {
            znCommand.registerHandler("warps", null, command);
        }

        return (System.nanoTime() - start) / 1_000_000;
    }
}
