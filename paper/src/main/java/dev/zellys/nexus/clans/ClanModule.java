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
package dev.zellys.nexus.clans;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.ZnRootCommand;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.config.NexusConfig;
import org.bukkit.permissions.PermissionDefault;
import dev.zellys.nexus.config.ModulePaths;

public final class ClanModule {
    private ClanModule() {
    }

    public static ClanService enable(ZellysNexus plugin, ZnRootCommand znCommand, NexusConfig.ClanSettings settings) {
        long start = System.nanoTime();
        ClanService service = new ClanService(new YamlStore(ModulePaths.resolveDataFile(plugin.getDataFolder().toPath(), "clans", "clans.yml")), settings.inviteSeconds(), settings.maxNameLength(), settings.friendlyFireDefault());
        service.update(settings);
        service.setEconomy(dev.zellys.nexus.economy.EconomyModule::service);
        service.setTranslator(plugin.translator());
        plugin.registerEvents("clans", new ClanListener(service));
        plugin.onPlayerErase("clans", person -> service.forget(person.ids(), person.names()));
        plugin.onModuleReload("clans", () -> {
            NexusConfig.ClanSettings s = plugin.config().clans();
            if (s != null) {
                service.update(s);
            }
        });
        ClanSubcommand cmd = new ClanSubcommand(plugin, plugin::translator, service, plugin.dialogs());
        if (znCommand != null) {
            znCommand.registerHandler("clans", null, cmd);
        }
        plugin.permission(ClanSubcommand.PLAYER_PERMISSION, PermissionDefault.TRUE);
        return service;
    }
}
