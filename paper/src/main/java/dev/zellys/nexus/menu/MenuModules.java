/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.menu;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.Messages;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

public final class MenuModules {
    private MenuModules() {
    }

    public static boolean enabled(ZellysNexus plugin, String module) {
        return plugin != null && plugin.config() != null && plugin.config().isModuleEnabled(module);
    }

    public static Component disabled(ZellysNexus plugin, String module) {
        return Messages.of(plugin.translator(), TranslationKey.CMD_MODULE_DISABLED, module);
    }

    public static boolean guardEnabled() {
        Plugin guard = Bukkit.getPluginManager().getPlugin("ZellysGuard");
        return guard != null && guard.isEnabled();
    }
}
