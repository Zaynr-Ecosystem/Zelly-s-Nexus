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

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.ban.BanScreens;
import dev.zellys.nexus.common.translation.TranslationKey;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

/** Owns the {@code screens:} settings: reading, editing (command and menu) and previewing. */
public final class ScreensService {
    public static final String PERMISSION = "zn.screens.admin";
    public static final int MAX_LINES = 12;
    public static final int MAX_LENGTH = 1024;
    public static final int DEFAULT_RESTART_ETA = 60;

    private final ZellysNexus plugin;
    private final BanScreens renderer;
    private volatile ScreenSettings settings = ScreenSettings.defaults();

    public ScreensService(@NotNull ZellysNexus plugin) {
        this.plugin = plugin;
        this.renderer = new BanScreens(plugin::translator, () -> settings,
                () -> plugin.config().ban().serverName());
        reload();
    }

    public void reload() {
        settings = ScreenSettings.from(plugin.getConfig().getConfigurationSection("screens"));
    }

    public @NotNull ScreenSettings settings() {
        return settings;
    }

    public @NotNull BanScreens renderer() {
        return renderer;
    }

    /** Typed text to stored text: a literal {@code \n} is a new line, outer blank lines are dropped. */
    public static @NotNull String normalize(@NotNull String raw) {
        return raw.replace("\r", "").replace("\\n", "\n").strip();
    }

    public static boolean tooLong(@NotNull String text) {
        return text.length() > MAX_LENGTH || text.split("\n", -1).length > MAX_LINES;
    }

    /** Saves a custom screen. Blank text, or the language default itself, means "default". */
    public boolean setTemplate(@NotNull ScreenKind kind, @NotNull String raw) {
        String text = normalize(raw);
        if (tooLong(text)) {
            return false;
        }
        boolean isDefault = text.equals(normalize(plugin.translator().get(kind.text())));
        save("screens.templates." + kind.id(), isDefault ? "" : text);
        return true;
    }

    public void reset(@NotNull ScreenKind kind) {
        save("screens.templates." + kind.id(), "");
    }

    public boolean isCustom(@NotNull ScreenKind kind) {
        return !settings.template(kind).isBlank();
    }

    /** "clear" or blank removes the link. */
    public void setLink(@NotNull String link, @NotNull String url) {
        String value = url.strip();
        save("screens.links." + link + "-url", value.equalsIgnoreCase("clear") ? "" : value);
    }

    public boolean setDateFormat(@NotNull String pattern) {
        if (pattern.isBlank()) {
            return false;
        }
        try {
            new SimpleDateFormat(pattern);
        } catch (IllegalArgumentException e) {
            return false;
        }
        save("screens.date-format", pattern);
        return true;
    }

    public void setEnabled(boolean enabled) {
        save("screens.enabled", enabled);
    }

    public void setMaintenanceMode(boolean maintenance) {
        save("screens.whitelist.maintenance_mode", maintenance);
    }

    private void save(String path, Object value) {
        plugin.getConfig().set(path, value);
        plugin.saveConfig();
        reload();
    }

    /** Seconds shown as {@code <eta>} on the restart screen. */
    public int restartEta() {
        File file = dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), "servercontrol");
        return YamlConfiguration.loadConfiguration(file).getInt("restart_eta_seconds", DEFAULT_RESTART_ETA);
    }

    /** A screen filled with sample data for {@code viewer}. */
    public @NotNull Component preview(@NotNull ScreenKind kind, @NotNull String viewer) {
        Date now = new Date();
        Date expires = kind == ScreenKind.BAN ? null : new Date(now.getTime() + 7L * 24 * 3600 * 1000);
        Map<String, String> values = renderer.values(viewer, viewer,
                plugin.translator().get(TranslationKey.SCREENS_PREVIEW_REASON), now, expires, "A1B2C3");
        values.put("eta", String.valueOf(restartEta()));
        values.put("players", String.valueOf(Bukkit.getOnlinePlayers().size()));
        values.put("max-players", String.valueOf(Bukkit.getMaxPlayers()));
        return renderer.render(kind, values);
    }
}
