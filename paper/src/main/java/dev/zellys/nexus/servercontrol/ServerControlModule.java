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
package dev.zellys.nexus.servercontrol;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.ZnRootCommand;
import org.bukkit.permissions.PermissionDefault;

public final class ServerControlModule {
    private static volatile ServerControlService activeService;

    private ServerControlModule() {
    }

    public static void disable() {
        ServerControlService current = activeService;
        activeService = null;
        if (current != null) {
            current.cancelCountdown();
        }
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand) {
        long start = System.nanoTime();
        ServerControlService service = new ServerControlService(plugin);
        activeService = service;
        plugin.onModuleReload("servercontrol", service::loadConfig);
        ServerControlSubcommand command = new ServerControlSubcommand(plugin, service);

        plugin.permission("zn.servercontrol.admin", PermissionDefault.OP);
        plugin.permission("zn.admin.owner", PermissionDefault.OP, "zn.servercontrol.admin");

        if (znCommand != null) {
            znCommand.registerHandler("servercontrol", null, command);
        }

        return (System.nanoTime() - start) / 1_000_000;
    }
}
