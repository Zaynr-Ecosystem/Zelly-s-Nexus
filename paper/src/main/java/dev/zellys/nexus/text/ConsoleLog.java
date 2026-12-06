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
package dev.zellys.nexus.text;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;

/** Console lines that come from the language files (EN/ES), so an admin reads them in the server language. */
public final class ConsoleLog {
    private static volatile Translator current = new Translator("en");

    private ConsoleLog() {
    }

    /** The translator for lines written by code that holds no plugin; set again whenever the language changes. */
    public static void use(Translator translator) {
        if (translator != null) {
            current = translator;
        }
    }

    public static String text(TranslationKey key, Object... args) {
        return current.get(key, args);
    }

    public static void info(Plugin plugin, TranslationKey key, Object... args) {
        log(plugin, Level.INFO, null, key, args);
    }

    public static void warning(Plugin plugin, TranslationKey key, Object... args) {
        log(plugin, Level.WARNING, null, key, args);
    }

    public static void severe(Plugin plugin, TranslationKey key, Object... args) {
        log(plugin, Level.SEVERE, null, key, args);
    }

    /** Logs the line with the exception attached, so the stack trace reaches the log file. */
    public static void log(Plugin plugin, Level level, Throwable error, TranslationKey key, Object... args) {
        if (plugin != null) {
            plugin.getLogger().log(level, text(plugin, key, args), error);
        }
    }

    /** For code that holds a logger and no plugin; English unless the translator is given. */
    public static void log(Logger logger, Translator translator, Level level, TranslationKey key, Object... args) {
        logger.log(level, (translator != null ? translator : new Translator("en")).get(key, args));
    }

    public static String text(Plugin plugin, TranslationKey key, Object... args) {
        return translator(plugin).get(key, args);
    }

    private static Translator translator(Plugin plugin) {
        if (plugin instanceof ZellysNexus nexus && nexus.translator() != null) {
            return nexus.translator();
        }
        FileConfiguration config = configOf(plugin);
        return config == null ? current : new Translator(config.getString("language", "en"));
    }

    /** The plugin config, or null before it exists (no data folder yet). */
    private static FileConfiguration configOf(Plugin plugin) {
        try {
            return plugin.getConfig();
        } catch (IllegalStateException | IllegalArgumentException noConfigYet) {
            return null;
        }
    }
}
