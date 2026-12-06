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
package dev.zellys.nexus.economy;

import dev.zellys.nexus.ZellysNexus;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.ServicePriority;

final class VaultHook {
    private static Object provider;

    private VaultHook() {
    }

    static void register(ZellysNexus plugin, EconomyService service) {
        VaultEconomyProvider created = new VaultEconomyProvider(service, () -> plugin.translator().activeLanguage());
        plugin.getServer().getServicesManager().register(Economy.class, created, plugin, ServicePriority.Normal);
        provider = created;
    }

    static void unregister(ZellysNexus plugin) {
        if (provider != null) {
            plugin.getServer().getServicesManager().unregister(Economy.class, provider);
            provider = null;
        }
    }
}
