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

import java.io.File;
import java.io.IOException;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

/** What the first-start guide has already shown, kept in data/setup-state.yml so a restart or a module toggle never repeats it. */
public final class SetupState {
    private static final String COMPLETED = "completed";
    private static final String CONSOLE_SHOWN = "console_banner_shown";
    private static final String ADMINS = "admins_notified";
    private static final String GUIDE = "guide_offered";
    private static final long DAY_MILLIS = 86_400_000L;

    private final File file;
    private final YamlConfiguration yaml;

    private SetupState(File file) {
        this.file = file;
        this.yaml = YamlConfiguration.loadConfiguration(file);
    }

    public static SetupState load(Plugin plugin) {
        return new SetupState(new File(plugin.getDataFolder(), "data/setup-state.yml"));
    }

    public boolean exists() {
        return file.exists();
    }

    public boolean completed() {
        return yaml.getBoolean(COMPLETED, false);
    }

    public boolean consoleBannerShown() {
        return yaml.getBoolean(CONSOLE_SHOWN, false);
    }

    /** True when this admin has never been told, or the reminder period has passed (0 days = never remind). */
    public boolean shouldNotifyAdmin(UUID admin, long nowMillis, int reminderDays) {
        long last = yaml.getLong(ADMINS + "." + admin, -1L);
        if (last < 0) {
            return true;
        }
        return reminderDays > 0 && nowMillis - last >= reminderDays * DAY_MILLIS;
    }

    public boolean isNotified(UUID admin) {
        return yaml.getLong(ADMINS + "." + admin, -1L) >= 0;
    }

    /** A server that starts for the first time: the guide is pending until an admin has looked at the modules. */
    public boolean markFreshInstall() {
        if (file.exists()) {
            return true;
        }
        yaml.set(COMPLETED, false);
        return save();
    }

    public boolean markCompleted() {
        yaml.set(COMPLETED, true);
        return save();
    }

    public boolean markConsoleBannerShown() {
        yaml.set(CONSOLE_SHOWN, true);
        return save();
    }

    public boolean markAdminNotified(UUID admin, long nowMillis) {
        yaml.set(ADMINS + "." + admin, nowMillis);
        return save();
    }

    /** True once the guide was shown to this player; a restart, a module toggle or a rejoin never shows it again. */
    public boolean guideOffered(UUID player) {
        return yaml.getBoolean(GUIDE + "." + player, false);
    }

    public boolean markGuideOffered(UUID player) {
        yaml.set(GUIDE + "." + player, true);
        return save();
    }

    public int adminsNotified() {
        ConfigurationSection section = yaml.getConfigurationSection(ADMINS);
        return section == null ? 0 : section.getKeys(false).size();
    }

    private boolean save() {
        try {
            File parent = file.getParentFile();
            if (parent != null) {
                parent.mkdirs();
            }
            yaml.save(file);
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
