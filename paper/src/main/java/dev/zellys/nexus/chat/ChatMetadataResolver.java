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
package dev.zellys.nexus.chat;

import dev.zellys.nexus.integration.LuckPermsHook;
import java.lang.reflect.Method;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public final class ChatMetadataResolver {
    private ChatMetadataResolver() {
    }

    public static String getPrefix(Player player) {
        if (player == null) {
            return "";
        }
        if (LuckPermsHook.isAvailable()) {
            String prefix = LuckPermsHook.getPrefix(player);
            if (prefix != null && !prefix.isBlank()) {
                return prefix;
            }
        }

        // Try Vault fallback
        try {
            Class<?> vaultChatClass = Class.forName("net.milkbowl.vault.chat.Chat");
            RegisteredServiceProvider<?> provider = Bukkit.getServicesManager().getRegistration(vaultChatClass);
            if (provider != null) {
                Object chat = provider.getProvider();
                Method m = chat.getClass().getMethod("getPlayerPrefix", Player.class);
                String prefix = (String) m.invoke(chat, player);
                if (prefix != null && !prefix.isBlank()) {
                    return prefix;
                }
            }
        } catch (Throwable ignored) {
        }

        return "";
    }

    public static String getSuffix(Player player) {
        if (player == null) {
            return "";
        }
        if (LuckPermsHook.isAvailable()) {
            String suffix = LuckPermsHook.getSuffix(player);
            if (suffix != null && !suffix.isBlank()) {
                return suffix;
            }
        }

        // Try Vault fallback
        try {
            Class<?> vaultChatClass = Class.forName("net.milkbowl.vault.chat.Chat");
            RegisteredServiceProvider<?> provider = Bukkit.getServicesManager().getRegistration(vaultChatClass);
            if (provider != null) {
                Object chat = provider.getProvider();
                Method m = chat.getClass().getMethod("getPlayerSuffix", Player.class);
                String suffix = (String) m.invoke(chat, player);
                if (suffix != null && !suffix.isBlank()) {
                    return suffix;
                }
            }
        } catch (Throwable ignored) {
        }

        return "";
    }

    public static String getGroup(Player player) {
        if (player == null) {
            return "default";
        }
        if (LuckPermsHook.isAvailable()) {
            String group = LuckPermsHook.getPrimaryGroup(player);
            if (group != null && !group.isBlank() && !"default".equals(group)) {
                return group;
            }
        }

        // Try Vault fallback
        try {
            Class<?> vaultChatClass = Class.forName("net.milkbowl.vault.chat.Chat");
            RegisteredServiceProvider<?> provider = Bukkit.getServicesManager().getRegistration(vaultChatClass);
            if (provider != null) {
                Object chat = provider.getProvider();
                Method m = chat.getClass().getMethod("getPrimaryGroup", Player.class);
                String group = (String) m.invoke(chat, player);
                if (group != null && !group.isBlank()) {
                    return group;
                }
            }
        } catch (Throwable ignored) {
        }

        return player.hasPermission("zn.admin") ? "admin" : "default";
    }
}
