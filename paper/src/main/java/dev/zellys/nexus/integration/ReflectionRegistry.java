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
package dev.zellys.nexus.integration;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.ConsoleLog;
import dev.zellys.nexus.ZellysNexus;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;

/**
 * The one list of every class and method Nexus reaches by reflection (Vault, LuckPerms, Floodgate, ViaVersion,
 * DiscordSRV, Zelly's Guard, Multiverse and the login bridge). The call sites take their class names from here
 * and the boot self-check resolves each entry against the real server; the Paper boot gate fails on a line that
 * starts with {@code [reflection-check] FAILED}.
 */
public final class ReflectionRegistry {
    public static final String FLOODGATE_API = "org.geysermc.floodgate.api.FloodgateApi";
    public static final String FLOODGATE_PLAYER = "org.geysermc.floodgate.api.player.FloodgatePlayer";
    public static final String VAULT_PERMISSION = "net.milkbowl.vault.permission.Permission";
    public static final String VAULT_CHAT = "net.milkbowl.vault.chat.Chat";
    public static final String VIA = "com.viaversion.viaversion.api.Via";
    public static final String VIA_API = "com.viaversion.viaversion.api.ViaAPI";
    public static final String DISCORDSRV = "github.scarsz.discordsrv.DiscordSRV";
    public static final String DISCORDSRV_UTIL = "github.scarsz.discordsrv.util.DiscordUtil";
    public static final String GUARD_API = "dev.zellys.guard.api.GuardApi";
    public static final String LUCKPERMS = "net.luckperms.api.LuckPerms";
    public static final String LP_USER_MANAGER = "net.luckperms.api.model.user.UserManager";
    public static final String LP_USER = "net.luckperms.api.model.user.User";
    public static final String LP_CACHED_DATA = "net.luckperms.api.cacheddata.CachedDataManager";
    public static final String LP_META_DATA = "net.luckperms.api.cacheddata.CachedMetaData";
    public static final String LP_CONTEXT_MANAGER = "net.luckperms.api.context.ContextManager";
    public static final String LP_CONTEXT_CALCULATOR = "net.luckperms.api.context.ContextCalculator";
    public static final String LP_CONTEXT_CONSUMER = "net.luckperms.api.context.ContextConsumer";

    private static final String UUID = "java.util.UUID";
    private static final String STRING = "java.lang.String";

    /** A method that must exist; {@code params == null} means "any overload with this name". */
    record Spec(String name, String... params) {
        static Spec any(String name) {
            return new Spec(name, (String[]) null);
        }
    }

    /** A class (from {@code plugin}, or from the server when plugin is null) and the public methods used on it. */
    record Target(String id, String plugin, String className, List<Spec> methods) {
    }

    private static final List<Target> TARGETS = List.of(
        new Target("floodgate.api", "floodgate", FLOODGATE_API, List.of(new Spec("getInstance"), new Spec("isFloodgatePlayer", UUID),
            new Spec("isFloodgateId", UUID), new Spec("getPlayer", UUID), new Spec("getPlayerPrefix"))),
        new Target("floodgate.player", "floodgate", FLOODGATE_PLAYER,
            List.of(new Spec("getCorrectUniqueId"), new Spec("getCorrectUsername"), new Spec("isLinked"))),
        new Target("vault.permission", "Vault", VAULT_PERMISSION,
            List.of(new Spec("playerHas", STRING, "org.bukkit.OfflinePlayer", STRING))),
        new Target("vault.chat", "Vault", VAULT_CHAT, List.of(new Spec("getPlayerPrefix", "org.bukkit.entity.Player"),
            new Spec("getPlayerSuffix", "org.bukkit.entity.Player"), new Spec("getPrimaryGroup", "org.bukkit.entity.Player"))),
        new Target("viaversion.via", "ViaVersion", VIA, List.of(new Spec("getAPI"))),
        new Target("viaversion.api", "ViaVersion", VIA_API, List.of(new Spec("getPlayerVersion", UUID))),
        new Target("discordsrv.main", "DiscordSRV", DISCORDSRV,
            List.of(new Spec("getPlugin"), new Spec("getDestinationTextChannelForGameChannelName", STRING))),
        new Target("discordsrv.util", "DiscordSRV", DISCORDSRV_UTIL, List.of(Spec.any("sendMessage"))),
        new Target("guard.api", "ZellysGuard", GUARD_API, List.of(new Spec("claimsOf", UUID), new Spec("moduleEnabled", STRING))),
        new Target("luckperms.api", "LuckPerms", LUCKPERMS,
            List.of(new Spec("getUserManager"), new Spec("getGroupManager"), new Spec("getContextManager"))),
        new Target("luckperms.users", "LuckPerms", LP_USER_MANAGER, List.of(new Spec("getUser", UUID))),
        new Target("luckperms.user", "LuckPerms", LP_USER, List.of(new Spec("getCachedData"))),
        new Target("luckperms.cached-data", "LuckPerms", LP_CACHED_DATA, List.of(new Spec("getMetaData"))),
        new Target("luckperms.meta", "LuckPerms", LP_META_DATA,
            List.of(new Spec("getPrefix"), new Spec("getSuffix"), new Spec("getMetaValue", STRING))),
        new Target("luckperms.contexts", "LuckPerms", LP_CONTEXT_MANAGER, List.of(new Spec("registerCalculator", LP_CONTEXT_CALCULATOR))),
        new Target("luckperms.consumer", "LuckPerms", LP_CONTEXT_CONSUMER, List.of(new Spec("accept", STRING, STRING))));

    /** Checks of runtime objects that no fixed class name describes (the login bridge, Multiverse). */
    private static final Map<String, Supplier<List<String>>> EXTRA = new ConcurrentHashMap<>();

    static {
        register("multiverse.world-manager", ReflectionRegistry::multiverseProblems);
    }

    private ReflectionRegistry() {
    }

    /** Multiverse 4 offers getMVWorldManager and Multiverse 5 offers getWorldManager on the plugin: one of them must exist. */
    private static List<String> multiverseProblems() {
        if (org.bukkit.Bukkit.getServer() == null) {
            return List.of();
        }
        org.bukkit.plugin.Plugin plugin = org.bukkit.Bukkit.getPluginManager().getPlugin("Multiverse-Core");
        if (plugin == null || !plugin.isEnabled()) {
            return List.of();
        }
        boolean found = java.util.Arrays.stream(plugin.getClass().getMethods())
            .anyMatch(m -> m.getName().equals("getMVWorldManager") || m.getName().equals("getWorldManager"));
        return found ? List.of() : List.of("neither getMVWorldManager nor getWorldManager exists on " + plugin.getClass().getName());
    }

    static List<Target> targets() {
        return TARGETS;
    }

    public static void register(String id, Supplier<List<String>> check) {
        EXTRA.put(id, check);
    }

    /** Every problem found, as {@code id: what is missing}; plugins that are not installed are skipped. */
    public static List<String> problems(Predicate<String> installed) {
        List<String> out = new ArrayList<>();
        for (Target target : TARGETS) {
            if (target.plugin() == null || installed.test(target.plugin())) {
                out.addAll(check(target));
            }
        }
        EXTRA.forEach((id, check) -> check.get().forEach(problem -> out.add(id + ": " + problem)));
        return out;
    }

    static List<String> check(Target target) {
        List<String> out = new ArrayList<>();
        Class<?> type;
        try {
            type = Class.forName(target.className());
        } catch (ClassNotFoundException | LinkageError e) {
            out.add(target.id() + ": class " + target.className() + " is missing");
            return out;
        }
        for (Spec spec : target.methods()) {
            String problem = missing(type, spec);
            if (problem != null) {
                out.add(target.id() + ": " + problem);
            }
        }
        return out;
    }

    private static String missing(Class<?> type, Spec spec) {
        if (spec.params() == null) {
            return java.util.Arrays.stream(type.getMethods()).anyMatch(m -> m.getName().equals(spec.name()))
                ? null : "method " + spec.name() + " is missing";
        }
        try {
            Class<?>[] parameters = new Class<?>[spec.params().length];
            for (int i = 0; i < parameters.length; i++) {
                parameters[i] = Class.forName(spec.params()[i]);
            }
            type.getMethod(spec.name(), parameters);
            return null;
        } catch (ReflectiveOperationException | LinkageError e) {
            return "method " + spec.name() + "(" + String.join(", ", spec.params()) + ") is missing";
        }
    }

    /** Logs the result once the server finished loading, when every optional plugin is enabled. */
    public static void logAtStartup(ZellysNexus plugin) {
        plugin.getServer().getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onLoad(ServerLoadEvent event) {
                List<String> problems = problems(name -> plugin.getServer().getPluginManager().isPluginEnabled(name));
                if (problems.isEmpty()) {
                    ConsoleLog.info(plugin, TranslationKey.CONSOLE_REFLECTION_OK, TARGETS.size(), EXTRA.size());
                } else {
                    problems.forEach(problem -> ConsoleLog.severe(plugin, TranslationKey.CONSOLE_REFLECTION_FAILED, problem));
                }
            }
        }, plugin);
    }
}
