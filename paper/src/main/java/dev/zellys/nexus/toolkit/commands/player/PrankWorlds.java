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
package dev.zellys.nexus.toolkit.commands.player;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;

/** The world list of {@code pranks.worlds} in the toolkit module config. Absent means every world. */
public final class PrankWorlds {
    private PrankWorlds() {
    }

    /** The list after flipping one world; {@code "*"} is first expanded to the loaded worlds. */
    public static List<String> toggle(List<String> current, List<String> loaded, String world) {
        List<String> next = new ArrayList<>(current.contains("*") ? loaded : current);
        if (!next.removeIf(name -> name.equalsIgnoreCase(world))) {
            next.add(world);
        }
        return List.copyOf(next);
    }

    static boolean save(ZellysNexus plugin, List<String> worlds) {
        File file = dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), "toolkit");
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        yaml.set((yaml.isConfigurationSection("toolkit") ? "toolkit." : "") + "pranks.worlds", worlds);
        try {
            yaml.save(file);
        } catch (IOException e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_FILE_SAVE_FAILED, file.getPath(), e.getMessage());
            return false;
        }
        plugin.reloadConfiguration();
        return true;
    }
}
