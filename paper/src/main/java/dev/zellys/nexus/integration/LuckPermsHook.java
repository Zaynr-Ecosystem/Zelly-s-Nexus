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
package dev.zellys.nexus.integration;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.clans.ClanModule;
import dev.zellys.nexus.clans.ClanService;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public final class LuckPermsHook {

    private static Object luckPermsApi;
    private static MethodHandle getUserManager;
    private static MethodHandle getUser;
    private static MethodHandle getCachedData;
    private static MethodHandle getMetaData;
    private static MethodHandle getPrefix;
    private static MethodHandle getSuffix;
    private static MethodHandle getMetaValue;
    private static MethodHandle getPrimaryGroup;
    private static boolean initialized = false;

    private LuckPermsHook() {}

    public static synchronized void init(ZellysNexus plugin) {
        if (initialized) return;
        initialized = true;

        if (Bukkit.getPluginManager().getPlugin("LuckPerms") == null) {
            return;
        }

        try {
            Class<?> lpClass = Class.forName("net.luckperms.api.LuckPerms");
            RegisteredServiceProvider<?> provider = Bukkit.getServicesManager().getRegistration(lpClass);
            if (provider == null) {
                return;
            }
            luckPermsApi = provider.getProvider();
            if (luckPermsApi == null) {
                return;
            }

            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            getUserManager = lookup.findVirtual(lpClass, "getUserManager", MethodType.methodType(Class.forName("net.luckperms.api.model.user.UserManager")));

            Class<?> userManagerClass = Class.forName("net.luckperms.api.model.user.UserManager");
            Class<?> userClass = Class.forName("net.luckperms.api.model.user.User");
            getUser = lookup.findVirtual(userManagerClass, "getUser", MethodType.methodType(userClass, UUID.class));

            Class<?> cachedDataClass = Class.forName("net.luckperms.api.cacheddata.CachedDataManager");
            getCachedData = lookup.findVirtual(userClass, "getCachedData", MethodType.methodType(cachedDataClass));

            Class<?> metaDataClass = Class.forName("net.luckperms.api.cacheddata.CachedMetaData");
            getMetaData = lookup.findVirtual(cachedDataClass, "getMetaData", MethodType.methodType(metaDataClass));

            getPrefix = lookup.findVirtual(metaDataClass, "getPrefix", MethodType.methodType(String.class));
            getSuffix = lookup.findVirtual(metaDataClass, "getSuffix", MethodType.methodType(String.class));
            getMetaValue = lookup.findVirtual(metaDataClass, "getMetaValue", MethodType.methodType(String.class, String.class));
            getPrimaryGroup = lookup.findVirtual(userClass, "getPrimaryGroup", MethodType.methodType(String.class));

            registerClanContext(plugin);
        } catch (Throwable t) {
            luckPermsApi = null;
        }
    }

    public static boolean isAvailable() {
        return luckPermsApi != null;
    }

    public static String getPrefix(Player player) {
        if (player == null || luckPermsApi == null || getUserManager == null) {
            return "";
        }
        try {
            Object userManager = getUserManager.invoke(luckPermsApi);
            if (userManager == null) return "";
            Object user = getUser.invoke(userManager, player.getUniqueId());
            if (user == null) return "";
            Object cachedData = getCachedData.invoke(user);
            if (cachedData == null) return "";
            Object metaData = getMetaData.invoke(cachedData);
            if (metaData == null) return "";
            String prefix = (String) getPrefix.invoke(metaData);
            return prefix != null ? prefix : "";
        } catch (Throwable t) {
            return "";
        }
    }

    public static String getSuffix(Player player) {
        if (player == null || luckPermsApi == null || getUserManager == null) {
            return "";
        }
        try {
            Object userManager = getUserManager.invoke(luckPermsApi);
            if (userManager == null) return "";
            Object user = getUser.invoke(userManager, player.getUniqueId());
            if (user == null) return "";
            Object cachedData = getCachedData.invoke(user);
            if (cachedData == null) return "";
            Object metaData = getMetaData.invoke(cachedData);
            if (metaData == null) return "";
            String suffix = (String) getSuffix.invoke(metaData);
            return suffix != null ? suffix : "";
        } catch (Throwable t) {
            return "";
        }
    }

    public static String getPrimaryGroup(Player player) {
        if (player == null || luckPermsApi == null || getUserManager == null) {
            return "default";
        }
        try {
            Object userManager = getUserManager.invoke(luckPermsApi);
            if (userManager == null) return "default";
            Object user = getUser.invoke(userManager, player.getUniqueId());
            if (user == null) return "default";
            String group = (String) getPrimaryGroup.invoke(user);
            return group != null ? group : "default";
        } catch (Throwable t) {
            return "default";
        }
    }

    public static String getMetaValue(Player player, String key, String def) {
        if (player == null || luckPermsApi == null || getUserManager == null) {
            return def;
        }
        try {
            Object userManager = getUserManager.invoke(luckPermsApi);
            if (userManager == null) return def;
            Object user = getUser.invoke(userManager, player.getUniqueId());
            if (user == null) return def;
            Object cachedData = getCachedData.invoke(user);
            if (cachedData == null) return def;
            Object metaData = getMetaData.invoke(cachedData);
            if (metaData == null) return def;
            String val = (String) getMetaValue.invoke(metaData, key);
            return val != null ? val : def;
        } catch (Throwable t) {
            return def;
        }
    }

    public static int getMetaInt(Player player, String key, int def) {
        String val = getMetaValue(player, key, null);
        if (val != null) {
            try {
                return Integer.parseInt(val.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return def;
    }

    private static void registerClanContext(ZellysNexus plugin) {
        try {
            Class<?> contextManagerClass = Class.forName("net.luckperms.api.context.ContextManager");
            Method getContextManager = luckPermsApi.getClass().getMethod("getContextManager");
            Object contextManager = getContextManager.invoke(luckPermsApi);
            if (contextManager == null) return;

            Class<?> contextCalculatorClass = Class.forName("net.luckperms.api.context.ContextCalculator");
            Class<?> contextConsumerClass = Class.forName("net.luckperms.api.context.ContextConsumer");
            Method acceptMethod = contextConsumerClass.getMethod("accept", String.class, String.class);

            Object proxy = Proxy.newProxyInstance(
                LuckPermsHook.class.getClassLoader(),
                new Class<?>[]{contextCalculatorClass},
                (p, method, args) -> {
                    if ("calculate".equals(method.getName()) && args.length >= 2) {
                        Object target = args[0];
                        Object consumer = args[1];
                        if (target instanceof Player player) {
                            ClanService clanService = plugin != null ? plugin.clans() : null;
                            if (clanService != null) {
                                ClanService.Clan clan = clanService.clanOf(player.getUniqueId());
                                if (clan != null && clan.name != null) {
                                    acceptMethod.invoke(consumer, "nexus:clan", clan.name.toLowerCase());
                                    boolean isLeader = clan.owner != null && clan.owner.equalsIgnoreCase(player.getUniqueId().toString());
                                    acceptMethod.invoke(consumer, "nexus:clan_role", isLeader ? "leader" : "member");
                                }
                            }
                        }
                    }
                    return null;
                }
            );

            Method registerCalculator = contextManagerClass.getMethod("registerCalculator", contextCalculatorClass);
            registerCalculator.invoke(contextManager, proxy);
        } catch (Throwable ignored) {
        }
    }
}
