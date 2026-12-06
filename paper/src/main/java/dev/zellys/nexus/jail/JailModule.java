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
package dev.zellys.nexus.jail;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.ZnRootCommand;
import org.bukkit.permissions.PermissionDefault;

public final class JailModule {
    private JailModule() {
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand) {
        long start = System.nanoTime();
        JailService service = new JailService(plugin);
        plugin.onPlayerErase("jail", person -> service.forget(person.ids()));
        plugin.onModuleReload("jail", service::loadConfig);
        JailSubcommand command = new JailSubcommand(plugin, service);

        plugin.permission("zn.jail.admin", PermissionDefault.OP);
        plugin.permission("zn.admin.t1", PermissionDefault.OP, "zn.jail.admin");

        plugin.registerEvents("jail", new JailListener(plugin, service));

        if (znCommand != null) {
            znCommand.registerHandler("jail", null, command);
        }

        return (System.nanoTime() - start) / 1_000_000;
    }
}
