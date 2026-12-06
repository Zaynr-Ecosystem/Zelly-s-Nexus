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
package dev.zellys.nexus.ban;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.config.ModulePaths;

public final class BanModule {
    private BanModule() {
    }

    public static BanService enable(ZellysNexus plugin, NexusConfig.BanSettings settings) {
        BanAudit audit = new BanAudit(ModulePaths.resolveDataFile(plugin.getDataFolder().toPath(), "ban", "ban-audit.yml"));
        BanService service = new BanService(plugin, settings, audit);
        plugin.registerEvents("ban", new BanListener(service));
        plugin.onModuleReload("ban", () -> service.update(plugin.config().ban()));
        return service;
    }
}
