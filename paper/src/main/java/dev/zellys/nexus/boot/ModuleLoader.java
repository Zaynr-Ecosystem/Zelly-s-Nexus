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
package dev.zellys.nexus.boot;

import dev.zellys.nexus.common.boot.BootReport;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import java.util.function.LongSupplier;
import java.util.logging.Level;
import org.bukkit.plugin.Plugin;

public final class ModuleLoader {
    private ModuleLoader() {
    }

    public static BootReport.Module load(Plugin plugin, Translator translator, String name, boolean enabled, LongSupplier body) {
        if (!enabled) {
            return new BootReport.Module(name, BootReport.State.DISABLED, 0L);
        }
        long start = System.nanoTime();
        try {
            long result = body.getAsLong();
            long elapsed = result > 0 ? result : (System.nanoTime() - start) / 1_000_000;
            return new BootReport.Module(name, BootReport.State.LOADED, elapsed);
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().log(Level.WARNING, translator.get(TranslationKey.BOOT_MODULE_FAILED, name), e);
            return new BootReport.Module(name, BootReport.State.FAILED, 0L);
        }
    }
}
