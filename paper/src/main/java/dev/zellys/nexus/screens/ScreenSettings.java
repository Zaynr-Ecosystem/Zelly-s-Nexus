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
package dev.zellys.nexus.screens;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Snapshot of the {@code screens:} section of the root config.yml. */
public record ScreenSettings(
        boolean enabled,
        @NotNull String dateFormat,
        @NotNull Map<String, String> links,
        @NotNull Map<ScreenKind, String> templates,
        boolean maintenanceMode
) {
    public static final String DEFAULT_DATE_FORMAT = "yyyy-MM-dd HH:mm";
    /** Link ids; the placeholder is {@code <id-url>}. */
    public static final List<String> LINKS = List.of("help", "appeal", "store", "discord");

    public static @NotNull ScreenSettings defaults() {
        return from(null);
    }

    public static @NotNull ScreenSettings from(@Nullable ConfigurationSection section) {
        Map<String, String> links = new LinkedHashMap<>();
        for (String link : LINKS) {
            links.put(link, string(section, "links." + link + "-url"));
        }
        Map<ScreenKind, String> templates = new EnumMap<>(ScreenKind.class);
        for (ScreenKind kind : ScreenKind.values()) {
            templates.put(kind, string(section, "templates." + kind.id()));
        }
        String dateFormat = string(section, "date-format");
        return new ScreenSettings(
                section == null || section.getBoolean("enabled", true),
                dateFormat.isBlank() ? DEFAULT_DATE_FORMAT : dateFormat,
                links,
                templates,
                section != null && section.getBoolean("whitelist.maintenance_mode", false));
    }

    public @NotNull String link(@NotNull String id) {
        return links.getOrDefault(id, "");
    }

    /** The custom text of a screen, or "" when the language default applies. */
    public @NotNull String template(@NotNull ScreenKind kind) {
        return templates.getOrDefault(kind, "");
    }

    private static String string(ConfigurationSection section, String path) {
        return section == null ? "" : section.getString(path, "");
    }
}
