/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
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
        return service;
    }
}
