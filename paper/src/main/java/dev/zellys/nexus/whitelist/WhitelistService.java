/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.whitelist;

import dev.zellys.nexus.ZellysNexus;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;

public class WhitelistService {
    private final ZellysNexus plugin;
    private String kickMessage = "<red><bold>Server Whitelist Active</bold></red><newline><newline><gray>You are not whitelisted on <yellow><server></yellow>.<newline><gray>Please contact the server administrator to request access.";
    private boolean broadcastChanges = true;

    public WhitelistService(ZellysNexus plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    public void loadConfig() {
        if (plugin == null || plugin.getDataFolder() == null) {
            return;
        }
        File configFile = new File(new File(plugin.getDataFolder(), "modules/whitelist"), "config.yml");
        if (configFile.exists()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(configFile);
            this.kickMessage = yaml.getString("kick-message", kickMessage);
            this.broadcastChanges = yaml.getBoolean("broadcast-changes", true);
        }
    }

    public boolean isWhitelistEnabled() {
        return Bukkit.getServer() != null && Bukkit.hasWhitelist();
    }

    public void setWhitelistEnabled(boolean enabled) {
        if (Bukkit.getServer() != null) {
            Bukkit.setWhitelist(enabled);
        }
    }

    public boolean addPlayer(String name) {
        if (Bukkit.getServer() == null || name == null || name.isBlank()) {
            return false;
        }
        OfflinePlayer op = Bukkit.getOfflinePlayer(name.trim());
        if (op.isWhitelisted()) {
            return false;
        }
        op.setWhitelisted(true);
        return true;
    }

    public boolean removePlayer(String name) {
        if (Bukkit.getServer() == null || name == null || name.isBlank()) {
            return false;
        }
        OfflinePlayer op = Bukkit.getOfflinePlayer(name.trim());
        if (!op.isWhitelisted()) {
            return false;
        }
        op.setWhitelisted(false);
        return true;
    }

    public boolean isWhitelisted(String name) {
        if (Bukkit.getServer() == null || name == null || name.isBlank()) {
            return false;
        }
        OfflinePlayer op = Bukkit.getOfflinePlayer(name.trim());
        return op.isWhitelisted();
    }

    public List<String> getWhitelistedPlayerNames() {
        if (Bukkit.getServer() == null) {
            return Collections.emptyList();
        }
        List<String> names = new ArrayList<>();
        for (OfflinePlayer op : Bukkit.getWhitelistedPlayers()) {
            String name = op.getName();
            if (name != null && !name.isBlank()) {
                names.add(name);
            }
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public void reload() {
        if (Bukkit.getServer() != null) {
            Bukkit.reloadWhitelist();
        }
        loadConfig();
    }

    public Component formatKickMessage(String playerName) {
        String serverName = Bukkit.getServer() != null ? Bukkit.getServer().getName() : "the server";
        String raw = kickMessage
                .replace("<player>", Objects.requireNonNullElse(playerName, "Player"))
                .replace("<server>", serverName);
        return MiniMessage.miniMessage().deserialize(raw);
    }

    public boolean broadcastChanges() {
        return broadcastChanges;
    }
}
