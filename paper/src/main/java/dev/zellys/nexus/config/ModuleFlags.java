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
package dev.zellys.nexus.config;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Nullable;

public final class ModuleFlags {
    private ModuleFlags() {
    }

    public static @Nullable Boolean parse(@Nullable String raw) {
        if (raw == null) {
            return null;
        }
        return switch (raw.toLowerCase(Locale.ROOT)) {
            case "on", "true", "enable" -> Boolean.TRUE;
            case "off", "false", "disable" -> Boolean.FALSE;
            default -> null;
        };
    }

    public static File file(ZellysNexus plugin, String module) {
        return ModuleLayout.configFile(plugin.getDataFolder(), module);
    }

    public static boolean get(ZellysNexus plugin, String module, String key, boolean fallback) {
        File file = file(plugin, module);
        return file.isFile() ? YamlConfiguration.loadConfiguration(file).getBoolean(key, fallback) : fallback;
    }

    public static boolean set(ZellysNexus plugin, String module, String key, boolean value) {
        File file = file(plugin, module);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        yaml.set(key, value);
        try {
            yaml.save(file);
        } catch (IOException e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_MODULEFLAGS_SAVE_FAILED, key, file.getPath(), e.getMessage());
            return false;
        }
        plugin.reloadConfiguration();
        return true;
    }
}
