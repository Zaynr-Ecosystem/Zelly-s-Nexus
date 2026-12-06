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
package dev.zellys.nexus.itemedit;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.config.NexusConfig;
import org.bukkit.permissions.PermissionDefault;

public final class ItemEditModule {
    private ItemEditModule() {
    }

    public static long enable(ZellysNexus plugin, ZnRootCommand znCommand, NexusConfig.ItemEditSettings settings) {
        long start = System.nanoTime();
        ItemStorage storage = new ItemStorage(plugin.getDataFolder().toPath());
        ItemEditSubcommand cmd = new ItemEditSubcommand(plugin, plugin::translator, storage, settings);
        plugin.onModuleReload("itemedit", () -> {
            NexusConfig.ItemEditSettings s = plugin.config().itemedit();
            if (s != null) {
                cmd.update(s);
            }
        });
        if (znCommand != null) {
            znCommand.registerHandler("itemedit", null, cmd);
        }
        plugin.permission(ItemEditSubcommand.PERMISSION, PermissionDefault.OP);
        plugin.permission(ItemEditSubcommand.LEGACY_PERMISSION, PermissionDefault.OP, ItemEditSubcommand.PERMISSION);
        return (System.nanoTime() - start) / 1_000_000;
    }
}
