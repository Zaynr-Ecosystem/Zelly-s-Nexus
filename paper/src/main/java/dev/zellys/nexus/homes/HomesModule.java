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
package dev.zellys.nexus.homes;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.ZnRootCommand;
import org.bukkit.permissions.PermissionDefault;

public final class HomesModule {
    private HomesModule() {
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand) {
        long start = System.nanoTime();
        HomesService service = new HomesService(plugin);
        plugin.onPlayerErase("homes", person -> service.forget(person.ids()));
        plugin.setHomesService(service);
        plugin.onModuleReload("homes", service::loadConfig);
        HomesSubcommand command = new HomesSubcommand(plugin, service);

        plugin.permission("zn.homes.use", PermissionDefault.TRUE);
        plugin.permission("zn.homes.set", PermissionDefault.TRUE);
        plugin.permission("zn.homes.delete", PermissionDefault.TRUE);
        plugin.permission("zn.homes.rename", PermissionDefault.TRUE);
        plugin.permission("zn.homes.public", PermissionDefault.TRUE);
        plugin.permission("zn.homes.bypass.cooldown", PermissionDefault.OP);
        plugin.permission("zn.homes.bypass.warmup", PermissionDefault.OP);
        plugin.permission("zn.homes.bypass.limit", PermissionDefault.OP);
        plugin.permission("zn.homes.limit.unlimited", PermissionDefault.OP);
        plugin.permission("zn.homes.admin", PermissionDefault.OP, "zn.homes.use", "zn.homes.set", "zn.homes.delete", "zn.homes.rename", "zn.homes.public", "zn.homes.bypass.cooldown", "zn.homes.bypass.warmup", "zn.homes.bypass.limit", "zn.homes.limit.unlimited");

        if (znCommand != null) {
            znCommand.registerHandler("homes", null, command);
        }

        return (System.nanoTime() - start) / 1_000_000;
    }
}
