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
package dev.zellys.nexus.kits;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.config.ModuleLayout;

/** The kits module: the enchantment limits come from its config; the commands check the module switch themselves. */
public final class KitsModule {
    private static volatile KitsSettings settings = KitsSettings.DEFAULTS;

    private KitsModule() {
    }

    public static long enable(ZellysNexus plugin) {
        long start = System.nanoTime();
        java.io.File file = ModuleLayout.configFile(plugin.getDataFolder(), "kits");
        settings = KitsSettings.load(file);
        plugin.onModuleReload("kits", () -> settings = KitsSettings.load(file));
        return (System.nanoTime() - start) / 1_000_000;
    }

    public static KitsSettings settings() {
        return settings;
    }
}
