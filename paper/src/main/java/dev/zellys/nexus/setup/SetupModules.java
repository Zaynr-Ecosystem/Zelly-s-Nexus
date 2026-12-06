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
package dev.zellys.nexus.setup;

import dev.zellys.nexus.config.RecommendedService;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.plugin.Plugin;

/** Switches modules on in their own config files; the one place "Enable all" writes. */
public final class SetupModules {
    private SetupModules() {
    }

    /** Switches the modules on; returns the ones that were off before, or null when a module file could not be written. */
    public static List<String> enable(Plugin plugin, List<String> modules) {
        List<String> changed = new ArrayList<>();
        for (String module : modules) {
            Boolean was = RecommendedService.setEnabled(plugin, module, true);
            if (was == null) {
                return null;
            }
            if (!was) {
                changed.add(module);
            }
        }
        return changed;
    }
}
