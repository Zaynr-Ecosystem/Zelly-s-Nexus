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

import dev.zellys.nexus.text.ConsoleLog;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.api.ClientModEnvironment;
import dev.zellys.nexus.clans.ClanService;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.homes.HomeRecord;
import dev.zellys.nexus.homes.HomesService;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.warps.WarpsService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class ClientModBridge implements PluginMessageListener, Listener {

    public static final String CHANNEL = "zelly:clientmod";
    public static final String SUBPROTOCOL = "ui/v1";

    private static final Gson GSON = new GsonBuilder().create();
    private static final Map<String, ExternalMenuHandler> EXTERNAL_HANDLERS = new ConcurrentHashMap<>();
    private static ClientModBridge instance;
    private static volatile ClientModEnvironment apiOverride;

    private final ZellysNexus plugin;
    private static final String VANILLA_MODE = "vanilla";

    private final Set<UUID> enabledPlayers = Collections.synchronizedSet(new HashSet<>());
    private final Set<UUID> vanillaMenuPlayers = Collections.synchronizedSet(new HashSet<>());
    private final Map<UUID, Set<String>> clientSupportedFeatures = new ConcurrentHashMap<>();

    public ClientModBridge(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    public static void init(ZellysNexus plugin) {
        if (instance != null) {
            return;
        }
        instance = new ClientModBridge(plugin);
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
        plugin.getServer().getMessenger().registerIncomingPluginChannel(plugin, CHANNEL, instance);
        plugin.getServer().getPluginManager().registerEvents(instance, plugin);
    }

    public static void shutdown(ZellysNexus plugin) {
        if (instance != null) {
            plugin.getServer().getMessenger().unregisterOutgoingPluginChannel(plugin, CHANNEL);
            plugin.getServer().getMessenger().unregisterIncomingPluginChannel(plugin, CHANNEL, instance);
            org.bukkit.event.HandlerList.unregisterAll(instance);
            instance = null;
        }
        apiOverride = null;
    }

    public static ClientModEnvironment currentEnvironment(ZellysNexus plugin) {
        ClientModEnvironment override = apiOverride;
        if (override != null) {
            return override;
        }
        ZellysNexus source = plugin != null ? plugin : (instance != null ? instance.plugin : null);
        if (source != null && source.config() != null && source.config().clientmod() != null) {
            return source.config().clientmod().toEnvironment();
        }
        return ClientModEnvironment.consumerDefault();
    }

    public static void activateClientMod(ZellysNexus plugin, ClientModEnvironment environment) {
        apiOverride = environment;
        broadcastProfileState();
    }

    public static void broadcastProfileState() {
        ClientModBridge bridge = instance;
        if (bridge == null) {
            return;
        }
        String payload = buildProfilePayload(bridge.plugin, false);
        var players = (bridge.plugin != null && bridge.plugin.getServer() != null)
                ? bridge.plugin.getServer().getOnlinePlayers()
                : Bukkit.getOnlinePlayers();
        for (Player p : players) {
            if (bridge.enabledPlayers.contains(p.getUniqueId())) {
                if (bridge.plugin != null && bridge.plugin.getServer() != null) {
                    dev.zellys.nexus.thread.ThreadRouter.owner(bridge.plugin, p, () -> {
                        if (p.isOnline() && bridge.enabledPlayers.contains(p.getUniqueId())) {
                            sendPayload(p, "profile_update", payload);
                        }
                    });
                } else {
                    sendPayload(p, "profile_update", payload);
                }
            }
        }
    }

    public static void broadcastHubData() {
        ClientModBridge bridge = instance;
        if (bridge == null) {
            return;
        }
        var players = (bridge.plugin != null && bridge.plugin.getServer() != null)
                ? bridge.plugin.getServer().getOnlinePlayers()
                : Bukkit.getOnlinePlayers();
        for (Player p : players) {
            if (bridge.enabledPlayers.contains(p.getUniqueId())
                    && dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(p)) {
                if (bridge.plugin != null && bridge.plugin.getServer() != null) {
                    dev.zellys.nexus.thread.ThreadRouter.owner(bridge.plugin, p, () -> {
                        if (p.isOnline()
                                && bridge.enabledPlayers.contains(p.getUniqueId())
                                && dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(p)) {
                            bridge.sendHubData(p);
                        }
                    });
                } else {
                    bridge.sendHubData(p);
                }
            }
        }
    }

    public static boolean isClientModUser(Player player) {
        return player != null && instance != null && instance.enabledPlayers.contains(player.getUniqueId());
    }

    public static boolean isVanillaMode(Player player) {
        return player != null && isVanillaMode(player.getUniqueId());
    }

    public static boolean isVanillaMode(UUID playerId) {
        return playerId != null && instance != null && instance.vanillaMenuPlayers.contains(playerId);
    }

    public static boolean prefersModMenus(Player player) {
        return player != null && prefersModMenus(player.getUniqueId());
    }

    public static boolean prefersModMenus(UUID playerId) {
        return playerId != null
            && instance != null
            && instance.enabledPlayers.contains(playerId)
            && !instance.vanillaMenuPlayers.contains(playerId)
            && isFeatureActiveForPlayer(instance, playerId, "ui_menus");
    }

    private static boolean isFeatureActiveForPlayer(ClientModBridge bridge, UUID playerId, String featureId) {
        if (!currentEnvironment(bridge.plugin).isFeatureEnabled(featureId)) {
            return false;
        }
        Set<String> supported = bridge.clientSupportedFeatures.get(playerId);
        return supported == null || supported.contains(featureId);
    }

    public static void registerExternalHandler(
        String menuPrefix,
        BiConsumer<Player, String> onAction,
        Consumer<UUID> onClose
    ) {
        if (menuPrefix == null || menuPrefix.isBlank() || onAction == null) {
            return;
        }
        EXTERNAL_HANDLERS.put(menuPrefix, new ExternalMenuHandler(onAction, onClose));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        enabledPlayers.remove(id);
        vanillaMenuPlayers.remove(id);
        clientSupportedFeatures.remove(id);
        dev.zellys.nexus.dialog.impl.ClientModDialogBridge.onClose(id);
        notifyExternalClose(id);
    }

    private void recordClientFeatures(Player player, String data) {
        try {
            Map<?, ?> map = GSON.fromJson(data, Map.class);
            if (map == null || !(map.get("features") instanceof Iterable<?> list)) {
                clientSupportedFeatures.remove(player.getUniqueId());
                return;
            }
            Set<String> parsed = new LinkedHashSet<>();
            for (Object item : list) {
                if (item instanceof String s && !s.isBlank()) {
                    parsed.add(s.trim().toLowerCase(Locale.ROOT));
                }
            }
            clientSupportedFeatures.put(player.getUniqueId(), Set.copyOf(parsed));
        } catch (RuntimeException ignored) {
            clientSupportedFeatures.remove(player.getUniqueId());
        }
    }

    private static List<String> orderedFeatures(ClientModEnvironment env) {
        List<String> ordered = new ArrayList<>();
        for (String id : ClientModEnvironment.DEFAULT_FEATURE_IDS) {
            if (env.isFeatureEnabled(id)) {
                ordered.add(id);
            }
        }
        for (String extra : env.enabledFeatures()) {
            if (!ordered.contains(extra)) {
                ordered.add(extra);
            }
        }
        return ordered;
    }

    private static String buildProfilePayload(ZellysNexus plugin, boolean includeStatus) {
        ClientModEnvironment env = currentEnvironment(plugin);
        Map<String, Object> payload = new LinkedHashMap<>();
        if (includeStatus) {
            payload.put("status", "ok");
            payload.put("subprotocol", SUBPROTOCOL);
        }
        payload.put("profile", env.profileId());
        payload.put("features", orderedFeatures(env));
        return GSON.toJson(payload);
    }

    private void applyMenuMode(Player player, String data) {
        try {
            Map<?, ?> map = GSON.fromJson(data, Map.class);
            Object mode = map == null ? null : map.get("mode");
            if (mode instanceof String m && VANILLA_MODE.equalsIgnoreCase(m)) {
                vanillaMenuPlayers.add(player.getUniqueId());
            } else {
                vanillaMenuPlayers.remove(player.getUniqueId());
            }
        } catch (RuntimeException e) {
            vanillaMenuPlayers.remove(player.getUniqueId());
        }
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!CHANNEL.equals(channel)) {
            return;
        }
        try {
            ByteArrayInputStream in = new ByteArrayInputStream(message);
            String subprotocol = readUtf(in);
            String messageType = readUtf(in);
            String data = readUtf(in);

            if (!SUBPROTOCOL.equals(subprotocol)) {
                return;
            }

            handleMessage(player, messageType, data);
        } catch (Exception e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_CLIENTBRIDGE_HANDLE_FAILED, player.getName(), e.getMessage());
        }
    }

    private void handleMessage(Player player, String messageType, String data) {
        switch (messageType) {
            case "hello" -> {
                if (!ensureListening(player)) {
                    ConsoleLog.warning(plugin, TranslationKey.CONSOLE_CLIENTBRIDGE_REGISTER_FAILED, CHANNEL, player.getName());
                }
                enabledPlayers.add(player.getUniqueId());
                recordClientFeatures(player, data);
                applyMenuMode(player, data);
                sendPayload(player, "welcome", buildProfilePayload(plugin, true));
                dev.zellys.nexus.auth.AuthService authService = dev.zellys.nexus.auth.AuthModule.service();
                boolean authActive = authService != null || plugin.isModuleEnabled("auth");
                boolean isAuthed = !authActive || (authService != null && authService.isAuthed(player.getUniqueId(), dev.zellys.nexus.auth.AuthModule.address(player)));
                boolean hasAccount = authActive && authService != null && authService.hasAccount(player.getUniqueId());
                sendPayload(player, "auth_status", GSON.toJson(Map.of(
                        "active", authActive,
                        "authenticated", isAuthed,
                        "registered", hasAccount,
                        "status", isAuthed ? "ok" : "info"
                )));
            }
            case "auth_submit" -> {
                handleAuthSubmit(player, data);
            }
            case "request_hub" -> {
                if (!dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(player)) {
                    sendUnauthenticatedError(player);
                    return;
                }
                if (plugin != null && plugin.getServer() != null) {
                    dev.zellys.nexus.thread.ThreadRouter.owner(plugin, player, () -> {
                        if (player.isOnline() && dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(player)) {
                            sendHubData(player);
                        }
                    });
                } else {
                    sendHubData(player);
                }
            }
            case "menu_mode" -> applyMenuMode(player, data);
            case "origin" -> {
                try {
                    Map<?, ?> map = GSON.fromJson(data, Map.class);
                    Object origin = map != null ? map.get("origin") : null;
                    if (origin != null) {
                        MenuOrigins.mark(player.getUniqueId(), String.valueOf(origin));
                    }
                } catch (RuntimeException ignored) {
                    // Malformed origin: the menu simply closes on Back.
                }
            }
            case "action" -> {
                if (!dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(player)) {
                    sendUnauthenticatedError(player);
                    return;
                }
                if (dispatchExternalAction(plugin, player, data)) {
                    return;
                }
                dev.zellys.nexus.dialog.impl.ClientModDialogBridge.onAction(plugin, player, data);
            }
            case "close" -> {
                dev.zellys.nexus.dialog.impl.ClientModDialogBridge.onClose(player.getUniqueId());
                notifyExternalClose(player.getUniqueId());
            }
            default -> {}
        }
    }

    private void sendUnauthenticatedError(Player player) {
        String msg = plugin.translator().get(dev.zellys.nexus.common.translation.TranslationKey.AUTH_NEED_LOGIN);
        sendPayload(player, "error", GSON.toJson(Map.of(
                "code", "unauthenticated",
                "status", "error",
                "message", msg
        )));
        // A menu that ignores every click looks frozen: close it and show the login screen instead.
        dev.zellys.nexus.dialog.impl.ClientModDialogBridge.onClose(player.getUniqueId());
        dev.zellys.nexus.auth.AuthService service = dev.zellys.nexus.auth.AuthModule.service();
        sendPayload(player, "close", "{}");
        sendPayload(player, "auth_status", GSON.toJson(Map.of(
                "active", true,
                "authenticated", false,
                "registered", service != null && service.hasAccount(player.getUniqueId()),
                "status", "info"
        )));
    }

    private void handleAuthSubmit(Player player, String data) {
        try {
            Map<?, ?> map = GSON.fromJson(data, Map.class);
            if (map == null) return;
            String action = (String) map.get("action");
            String password = (String) map.get("password");
            if (action == null || password == null) return;
            if ("recover".equalsIgnoreCase(action)) {
                dev.zellys.nexus.thread.ThreadRouter.owner(plugin, player, () -> {
                    dev.zellys.nexus.auth.AuthService recoverService = dev.zellys.nexus.auth.AuthModule.service();
                    if (recoverService != null && recoverService.hasAccount(player.getUniqueId())) {
                        dev.zellys.nexus.auth.AuthForm.recover(plugin.translator(), recoverService, player);
                    }
                });
                return;
            }

            dev.zellys.nexus.thread.ThreadRouter.owner(plugin, player, () -> {
                dev.zellys.nexus.auth.AuthService service = dev.zellys.nexus.auth.AuthModule.service();
                if (service == null) return;
                UUID playerId = player.getUniqueId();
                String ip = dev.zellys.nexus.auth.AuthModule.address(player);
                String playerName = player.getName();
                boolean isRegister = "register".equalsIgnoreCase(action);
                dev.zellys.nexus.auth.AuthModule.runAsyncAuth(
                    plugin.getServer(),
                    player,
                    () -> isRegister
                        ? service.register(playerId, ip, password, playerName)
                        : service.login(playerId, ip, password),
                    result -> {
                        if (result == dev.zellys.nexus.auth.AuthService.AuthResult.OK) {
                            TranslationKey okKey = isRegister ? TranslationKey.AUTH_REGISTERED : TranslationKey.AUTH_LOGGED_IN;
                            Messages.send(player, plugin.translator(), okKey);
                            sendFeedback(player, "ok", plugin.translator().get(okKey));
                            dev.zellys.nexus.auth.AuthModule.onLoginSuccess(plugin, player);
                        } else {
                            dev.zellys.nexus.common.translation.TranslationKey errorKey = switch (result) {
                                case WRONG_PASSWORD -> dev.zellys.nexus.common.translation.TranslationKey.AUTH_WRONG_PASSWORD;
                                case ALREADY_REGISTERED -> dev.zellys.nexus.common.translation.TranslationKey.AUTH_ALREADY_REGISTERED;
                                case NOT_REGISTERED -> dev.zellys.nexus.common.translation.TranslationKey.AUTH_NOT_REGISTERED;
                                case SHORT_PASSWORD -> dev.zellys.nexus.common.translation.TranslationKey.AUTH_SHORT_PASSWORD;
                                case LONG_PASSWORD -> dev.zellys.nexus.common.translation.TranslationKey.AUTH_LONG_PASSWORD;
                                case WEAK_PASSWORD -> dev.zellys.nexus.common.translation.TranslationKey.AUTH_WEAK_PASSWORD;
                                case LOCKED_OUT -> dev.zellys.nexus.common.translation.TranslationKey.AUTH_TOO_MANY_ATTEMPTS;
                                default -> dev.zellys.nexus.common.translation.TranslationKey.AUTH_UNAVAILABLE;
                            };
                            long remaining = result == dev.zellys.nexus.auth.AuthService.AuthResult.LOCKED_OUT
                                ? service.security().checkLock(playerId, ip).remainingSeconds()
                                : 60L;
                            String errorMsg = switch (result) {
                                case SHORT_PASSWORD -> plugin.translator().get(errorKey, service.security().minPasswordLength());
                                case LONG_PASSWORD -> plugin.translator().get(errorKey, service.security().maxPasswordLength());
                                case LOCKED_OUT -> plugin.translator().get(errorKey, remaining);
                                default -> plugin.translator().get(errorKey);
                            };
                            boolean registered = service.hasAccount(playerId);
                            sendPayload(player, "auth_status", GSON.toJson(Map.of(
                                "active", true,
                                "authenticated", false,
                                "registered", registered,
                                "status", "error",
                                "error", errorMsg
                            )));
                        }
                    }
                );
            });
        } catch (Exception e) {
            ConsoleLog.warning(plugin, TranslationKey.CONSOLE_CLIENTBRIDGE_AUTH_FAILED, e.getMessage());
        }
    }

    public void sendHubData(Player player) {
        if (!dev.zellys.nexus.auth.AuthModule.isPlayerAuthed(player)) {
            return;
        }
        boolean isAdmin = player.hasPermission("zn.admin");

        Map<String, Object> hubData = new LinkedHashMap<>();
        hubData.put("isAdmin", isAdmin);

        Map<String, Object> playerData = new LinkedHashMap<>();
        playerData.put("name", player.getName());
        playerData.put("uuid", player.getUniqueId().toString());
        playerData.put("world", player.getWorld().getName());
        playerData.put("ping", player.getPing());
        hubData.put("player", playerData);

        List<Map<String, Object>> homesList = new ArrayList<>();
        HomesService homesService = plugin.homes();
        if (homesService != null) {
            Map<String, HomeRecord> homesMap = homesService.getHomes(player.getUniqueId());
            if (homesMap != null) {
                for (HomeRecord hr : homesMap.values()) {
                    Map<String, Object> h = new LinkedHashMap<>();
                    h.put("name", hr.name());
                    h.put("world", hr.world());
                    h.put("x", Math.round(hr.x()));
                    h.put("y", Math.round(hr.y()));
                    h.put("z", Math.round(hr.z()));
                    homesList.add(h);
                }
            }
        }
        hubData.put("homes", homesList);

        List<String> warpsList = new ArrayList<>();
        WarpsService warpsService = plugin.warps();
        if (warpsService != null) {
            warpsList.addAll(warpsService.getAllWarps().keySet());
        }
        hubData.put("warps", warpsList);

        Map<String, Object> clanData = new LinkedHashMap<>();
        ClanService clanService = plugin.clans();
        if (clanService != null) {
            ClanService.Clan clan = clanService.clanOf(player.getUniqueId());
            if (clan != null) {
                clanData.put("hasClan", true);
                clanData.put("name", clan.name);
                clanData.put("tag", clan.name);
                clanData.put("owner", clan.owner.equalsIgnoreCase(player.getUniqueId().toString()));
                Translator translator = plugin.translator();
                clanData.put("role", clan.owner.equalsIgnoreCase(player.getUniqueId().toString())
                        ? translator.get(TranslationKey.CLAN_ROLE_LEADER)
                        : translator.get(TranslationKey.CLAN_ROLE_MEMBER));
                clanData.put("membersCount", clan.members.size());
            } else {
                clanData.put("hasClan", false);
            }
        } else {
            clanData.put("hasClan", false);
        }
        hubData.put("clan", clanData);

        Map<String, Boolean> modulesMap = new LinkedHashMap<>();
        if (plugin.config() != null) {
            for (String mod : dev.zellys.nexus.config.NexusConfig.MODULE_IDS) {
                modulesMap.put(mod, plugin.config().isModuleEnabled(mod));
            }
        }
        boolean guardPresent = Bukkit.getPluginManager().isPluginEnabled("ZellysGuard");
        Object guardApiInstance = null;
        java.lang.reflect.Method moduleEnabledMethod = null;
        if (guardPresent) {
            try {
                for (Class<?> serviceClass : Bukkit.getServicesManager().getKnownServices()) {
                    if (serviceClass.getName().equals(ReflectionRegistry.GUARD_API)) {
                        org.bukkit.plugin.RegisteredServiceProvider<?> reg = Bukkit.getServicesManager().getRegistration(serviceClass);
                        if (reg != null) {
                            guardApiInstance = reg.getProvider();
                            moduleEnabledMethod = serviceClass.getMethod("moduleEnabled", String.class);
                            break;
                        }
                    }
                }
            } catch (Throwable e) { guardPresent = guardPresent && guardApiInstance != null; }
        }
        for (String gmod : List.of("claims", "locks", "regions", "stones", "graves", "pvp", "logging", "antixray", "guard")) {
            boolean enabled = guardPresent;
            if (guardPresent && guardApiInstance != null && moduleEnabledMethod != null && !"guard".equals(gmod)) {
                try {
                    enabled = (boolean) moduleEnabledMethod.invoke(guardApiInstance, gmod);
                } catch (Throwable e) { guardPresent = guardPresent && guardApiInstance != null; }
            }
            // Locks are BlockProt Reloaded's job: Guard has no such module.
            if ("locks".equals(gmod)) {
                enabled = Bukkit.getPluginManager().isPluginEnabled("BlockProtReloaded");
            }
            modulesMap.put("guard_" + gmod, enabled);
            if (!modulesMap.containsKey(gmod)) {
                modulesMap.put(gmod, enabled);
            }
        }
        hubData.put("modules", modulesMap);
        Map<String, Integer> protection = GuardClaims.summary(player.getUniqueId(), guardApiInstance);
        if (protection != null) {
            hubData.put("protection", protection);
        }

        if (isAdmin) {
            Map<String, Object> adminData = new LinkedHashMap<>();
            double[] tps = Bukkit.getTPS();
            adminData.put("tps", tps.length > 0 ? Math.round(tps[0] * 10.0) / 10.0 : 20.0);
            long totalMem = Runtime.getRuntime().totalMemory() / (1024 * 1024);
            long freeMem = Runtime.getRuntime().freeMemory() / (1024 * 1024);
            adminData.put("ramUsedMb", totalMem - freeMem);
            adminData.put("ramTotalMb", totalMem);
            adminData.put("onlineCount", Bukkit.getOnlinePlayers().size());
            adminData.put("nexusModules", modulesMap);
            hubData.put("admin", adminData);
        }

        String json = GSON.toJson(hubData);
        sendPayload(player, "hub_data", json);
    }

    public static void sendFeedback(Player player, String status, String message) {
        if (player == null || message == null || message.isBlank()) {
            return;
        }
        String normalized = (status == null || status.isBlank()) ? "info" : status;
        sendPayload(player, "feedback", GSON.toJson(Map.of(
                "status", normalized,
                "message", message
        )));
    }

    static boolean ensureListening(Player player) {
        if (player.getListeningPluginChannels().contains(CHANNEL)) {
            return true;
        }
        try {
            if (PublicReflect.method(player.getClass(), "channels").invoke(player) instanceof Set<?> channels) {
                Set.class.getMethod("add", Object.class).invoke(channels, CHANNEL);
                return player.getListeningPluginChannels().contains(CHANNEL);
            }
        } catch (ReflectiveOperationException | UnsupportedOperationException e) {
            return false;
        }
        return false;
    }

    public static void sendPayload(Player player, String messageType, String data) {
        if (instance == null || !player.isOnline()) {
            return;
        }
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            writeUtf(out, SUBPROTOCOL);
            writeUtf(out, messageType);
            writeUtf(out, data != null ? data : "{}");
            player.sendPluginMessage(instance.plugin, CHANNEL, out.toByteArray());
        } catch (Exception e) {
            ConsoleLog.warning(instance.plugin, TranslationKey.CONSOLE_CLIENTBRIDGE_SEND_FAILED, e.getMessage());
        }
    }

    private static void writeUtf(ByteArrayOutputStream out, String s) throws IOException {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        writeVarInt(out, bytes.length);
        out.write(bytes);
    }

    private static void writeVarInt(ByteArrayOutputStream out, int value) {
        while ((value & -128) != 0) {
            out.write(value & 127 | 128);
            value >>>= 7;
        }
        out.write(value & 127);
    }

    private static String readUtf(ByteArrayInputStream in) throws IOException {
        int length = readVarInt(in);
        byte[] bytes = new byte[length];
        int read = in.read(bytes);
        if (read < length) {
            throw new EOFException("Truncated packet UTF string");
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static int readVarInt(ByteArrayInputStream in) throws IOException {
        int value = 0;
        int position = 0;
        while (true) {
            int b = in.read();
            if (b == -1) throw new EOFException("End of stream reading VarInt");
            value |= (b & 127) << position;
            if ((b & 128) == 0) break;
            position += 7;
            if (position >= 32) throw new RuntimeException("VarInt is too big");
        }
        return value;
    }

    static boolean dispatchExternalAction(Player player, String data) {
        return dispatchExternalAction(instance != null ? instance.plugin : null, player, data);
    }

    static boolean dispatchExternalAction(ZellysNexus plugin, Player player, String data) {
        if (player == null || data == null || EXTERNAL_HANDLERS.isEmpty()) {
            return false;
        }
        try {
            Map<?, ?> map = GSON.fromJson(data, Map.class);
            if (map == null || !(map.get("menuId") instanceof String menuId)) {
                return false;
            }
            for (Map.Entry<String, ExternalMenuHandler> entry : EXTERNAL_HANDLERS.entrySet()) {
                if (menuId.startsWith(entry.getKey())) {
                    BiConsumer<Player, String> handler = entry.getValue().onAction();
                    if (plugin != null && plugin.getServer() != null) {
                        dev.zellys.nexus.thread.ThreadRouter.owner(plugin, player, () -> {
                            if (player.isOnline()) {
                                handler.accept(player, data);
                            }
                        });
                    } else {
                        handler.accept(player, data);
                    }
                    return true;
                }
            }
        } catch (RuntimeException ignored) {
        }
        return false;
    }

    static void notifyExternalClose(UUID playerId) {
        if (playerId == null) {
            return;
        }
        for (ExternalMenuHandler handler : EXTERNAL_HANDLERS.values()) {
            if (handler.onClose() != null) {
                handler.onClose().accept(playerId);
            }
        }
    }

    private record ExternalMenuHandler(BiConsumer<Player, String> onAction, Consumer<UUID> onClose) {
    }

    /*
     * ensureListening: Paper drops a plugin message unless the channel is in the
     * connection's registered set, and a Fabric client that registered the channel
     * during the configuration phase is missing from the play-phase set; a hello on
     * the channel proves the client listens, so the channel is added to that set.
     */
}
