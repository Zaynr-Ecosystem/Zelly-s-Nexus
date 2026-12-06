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
package dev.zellys.nexus.menu;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.Messages;
import net.kyori.adventure.text.Component;

public final class MenuModules {
    private MenuModules() {
    }

    public static boolean enabled(ZellysNexus plugin, String module) {
        return plugin != null && plugin.config() != null && plugin.config().isModuleEnabled(module);
    }

    public static Component disabled(ZellysNexus plugin, String module) {
        return Messages.of(plugin.translator(), TranslationKey.CMD_MODULE_DISABLED, plugin.translator().getModuleTitle(module));
    }
}
