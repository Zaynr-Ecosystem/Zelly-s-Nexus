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
package dev.zellys.nexus.motd;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.util.CachedServerIcon;

public class MotdService {
    public record Preset(String name, String line1, String line2) {
    }

    private final ZellysNexus plugin;
    private String line1 = "<gold><bold>Zelly's Nexus</bold></gold> <dark_gray>| <yellow>Survival Server</yellow>";
    private String line2 = "<gray>Welcome to our server!</gray>";
    private String iconFile = "server-icon.png";
    private final Map<String, Preset> presets = new HashMap<>();
    private CachedServerIcon cachedIcon;

    public MotdService(ZellysNexus plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    public void loadConfig() {
        if (plugin == null || plugin.getDataFolder() == null) {
            return;
        }
        File configFile = dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), "motd");
        if (configFile.exists()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(configFile);
            this.line1 = yaml.getString("line-1", line1);
            this.line2 = yaml.getString("line-2", line2);
            this.iconFile = yaml.getString("icon-file", "server-icon.png");

            presets.clear();
            ConfigurationSection sec = yaml.getConfigurationSection("presets");
            if (sec != null) {
                for (String key : sec.getKeys(false)) {
                    String l1 = sec.getString(key + ".line-1", "");
                    String l2 = sec.getString(key + ".line-2", "");
                    presets.put(key.toLowerCase(), new Preset(key, l1, l2));
                }
            }
        }
        loadIcon(iconFile);
    }

    public String line1() {
        return line1;
    }

    public String line2() {
        return line2;
    }

    public String iconFile() {
        return iconFile;
    }

    public CachedServerIcon cachedIcon() {
        return cachedIcon;
    }

    public Map<String, Preset> presets() {
        return Collections.unmodifiableMap(presets);
    }

    public void setLine1(String line) {
        this.line1 = line != null ? line : "";
        saveConfig();
    }

    public void setLine2(String line) {
        this.line2 = line != null ? line : "";
        saveConfig();
    }

    public boolean applyPreset(String name) {
        if (name == null) return false;
        Preset p = presets.get(name.toLowerCase());
        if (p == null) return false;
        this.line1 = p.line1();
        this.line2 = p.line2();
        saveConfig();
        return true;
    }

    public boolean setIcon(String filename) {
        boolean loaded = loadIcon(filename);
        if (loaded) {
            this.iconFile = filename;
            saveConfig();
        }
        return loaded;
    }

    public boolean loadIcon(String filename) {
        if (plugin == null || Bukkit.getServer() == null || filename == null || filename.isBlank()) {
            return false;
        }
        File iconsDir = new File(dev.zellys.nexus.config.ModuleLayout.moduleDir(plugin.getDataFolder(), "motd"), "icons");
        if (!iconsDir.exists()) {
            iconsDir.mkdirs();
        }
        File file = new File(iconsDir, filename);
        if (!file.exists()) {
            file = new File(filename);
        }
        if (!file.exists() || !file.isFile()) {
            return false;
        }
        try {
            BufferedImage image = ImageIO.read(file);
            if (image == null || image.getWidth() != 64 || image.getHeight() != 64) {
                return false;
            }
            this.cachedIcon = Bukkit.loadServerIcon(file);
            return this.cachedIcon != null;
        } catch (Throwable t) {
            return false;
        }
    }

    public List<String> listAvailableIcons() {
        if (plugin == null) return Collections.emptyList();
        File iconsDir = new File(dev.zellys.nexus.config.ModuleLayout.moduleDir(plugin.getDataFolder(), "motd"), "icons");
        if (!iconsDir.exists() || !iconsDir.isDirectory()) {
            return Collections.emptyList();
        }
        File[] files = iconsDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".png"));
        if (files == null) return Collections.emptyList();
        List<String> list = new ArrayList<>();
        for (File f : files) {
            list.add(f.getName());
        }
        Collections.sort(list);
        return list;
    }

    public Component buildMotdComponent() {
        Component c1 = parseText(line1);
        Component c2 = parseText(line2);
        return c1.append(Component.newline()).append(c2);
    }

    public static Component parseText(String input) {
        if (input == null || input.isBlank()) {
            return Component.empty();
        }
        if (input.contains("&") || input.contains("\u00a7")) {
            return LegacyComponentSerializer.legacyAmpersand().deserialize(input);
        }
        return MiniMessage.miniMessage().deserialize(input);
    }

    private void saveConfig() {
        if (plugin == null || plugin.getDataFolder() == null) {
            return;
        }
        File configFile = dev.zellys.nexus.config.ModuleLayout.configFile(plugin.getDataFolder(), "motd");
        if (configFile.exists()) {
            try {
                YamlConfiguration yaml = YamlConfiguration.loadConfiguration(configFile);
                yaml.set("line-1", line1);
                yaml.set("line-2", line2);
                yaml.set("icon-file", iconFile);
                yaml.save(configFile);
            } catch (IOException e) { if (plugin != null) ConsoleLog.warning(plugin, TranslationKey.CONSOLE_MOTD_SAVE_FAILED, e.getMessage()); }
        }
    }
}
