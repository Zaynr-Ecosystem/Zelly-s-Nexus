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
package dev.zellys.nexus.chat;

import dev.zellys.nexus.integration.PublicReflect;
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
            Class<?> vaultChatClass = Class.forName(dev.zellys.nexus.integration.ReflectionRegistry.VAULT_CHAT);
            RegisteredServiceProvider<?> provider = Bukkit.getServicesManager().getRegistration(vaultChatClass);
            if (provider != null) {
                Object chat = provider.getProvider();
                Method m = PublicReflect.method(chat.getClass(), "getPlayerPrefix", Player.class);
                String prefix = (String) m.invoke(chat, player);
                if (prefix != null && !prefix.isBlank()) {
                    return prefix;
                }
            }
        } catch (Throwable e) {
            return "";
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
            Class<?> vaultChatClass = Class.forName(dev.zellys.nexus.integration.ReflectionRegistry.VAULT_CHAT);
            RegisteredServiceProvider<?> provider = Bukkit.getServicesManager().getRegistration(vaultChatClass);
            if (provider != null) {
                Object chat = provider.getProvider();
                Method m = PublicReflect.method(chat.getClass(), "getPlayerSuffix", Player.class);
                String suffix = (String) m.invoke(chat, player);
                if (suffix != null && !suffix.isBlank()) {
                    return suffix;
                }
            }
        } catch (Throwable e) {
            return "";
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
            Class<?> vaultChatClass = Class.forName(dev.zellys.nexus.integration.ReflectionRegistry.VAULT_CHAT);
            RegisteredServiceProvider<?> provider = Bukkit.getServicesManager().getRegistration(vaultChatClass);
            if (provider != null) {
                Object chat = provider.getProvider();
                Method m = PublicReflect.method(chat.getClass(), "getPrimaryGroup", Player.class);
                String group = (String) m.invoke(chat, player);
                if (group != null && !group.isBlank()) {
                    return group;
                }
            }
        } catch (Throwable e) {
            return player.hasPermission("zn.admin") ? "admin" : "default";
        }

        return player.hasPermission("zn.admin") ? "admin" : "default";
    }
}
