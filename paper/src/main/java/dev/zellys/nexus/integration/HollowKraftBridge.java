/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.integration;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.clans.ClanService;
import dev.zellys.nexus.homes.HomeRecord;
import dev.zellys.nexus.homes.HomesService;
import dev.zellys.nexus.warps.WarpsService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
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
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class HollowKraftBridge implements PluginMessageListener {

    public static final String CHANNEL = "zelly:hollowkraft";
    public static final String SUBPROTOCOL = "ui/v1";

    private static final Gson GSON = new GsonBuilder().create();
    private static HollowKraftBridge instance;

    private final ZellysNexus plugin;
    private final Set<UUID> enabledPlayers = Collections.synchronizedSet(new HashSet<>());

    public HollowKraftBridge(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    public static void init(ZellysNexus plugin) {
        if (instance != null) {
            return;
        }
        instance = new HollowKraftBridge(plugin);
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
        plugin.getServer().getMessenger().registerIncomingPluginChannel(plugin, CHANNEL, instance);
    }

    public static void shutdown(ZellysNexus plugin) {
        if (instance != null) {
            plugin.getServer().getMessenger().unregisterOutgoingPluginChannel(plugin, CHANNEL);
            plugin.getServer().getMessenger().unregisterIncomingPluginChannel(plugin, CHANNEL, instance);
            instance = null;
        }
    }

    public static void broadcastHubData() {
        if (instance != null) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (instance.enabledPlayers.contains(p.getUniqueId())) {
                    instance.sendHubData(p);
                }
            }
        }
    }

    public static boolean isHollowKraftUser(Player player) {
        return instance != null && instance.enabledPlayers.contains(player.getUniqueId());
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
            plugin.getLogger().warning("[HollowKraftBridge] Failed to handle message from " + player.getName() + ": " + e.getMessage());
        }
    }

    private void handleMessage(Player player, String messageType, String data) {
        switch (messageType) {
            case "hello" -> {
                enabledPlayers.add(player.getUniqueId());
                sendPayload(player, "welcome", "{\"status\":\"ok\",\"subprotocol\":\"" + SUBPROTOCOL + "\"}");
                dev.zellys.nexus.auth.AuthService authService = dev.zellys.nexus.auth.AuthModule.service();
                boolean isAuthed = authService != null && authService.isAuthed(player.getUniqueId(), dev.zellys.nexus.auth.AuthModule.address(player));
                boolean hasAccount = authService != null && authService.hasAccount(player.getUniqueId());
                sendPayload(player, "auth_status", "{\"authenticated\":" + isAuthed + ",\"registered\":" + hasAccount + "}");
            }
            case "auth_submit" -> {
                handleAuthSubmit(player, data);
            }
            case "request_hub" -> {
                sendHubData(player);
            }
            case "action", "close" -> {
            }
            default -> {}
        }
    }

    private void handleAuthSubmit(Player player, String data) {
        try {
            Map<?, ?> map = GSON.fromJson(data, Map.class);
            if (map == null) return;
            String action = (String) map.get("action");
            String password = (String) map.get("password");
            if (action == null || password == null) return;

            Bukkit.getScheduler().runTask(plugin, () -> {
                dev.zellys.nexus.auth.AuthService service = dev.zellys.nexus.auth.AuthModule.service();
                if (service == null) return;
                String ip = dev.zellys.nexus.auth.AuthModule.address(player);
                boolean isRegister = "register".equalsIgnoreCase(action);
                dev.zellys.nexus.auth.AuthService.AuthResult result;
                if (isRegister) {
                    result = service.register(player.getUniqueId(), ip, password, player.getName());
                } else {
                    result = service.login(player.getUniqueId(), ip, password);
                }
                if (result == dev.zellys.nexus.auth.AuthService.AuthResult.OK) {
                    sendPayload(player, "auth_status", "{\"authenticated\":true}");
                    player.sendMessage(dev.zellys.nexus.text.Messages.of(plugin.translator(),
                            isRegister ? dev.zellys.nexus.common.translation.TranslationKey.AUTH_REGISTERED : dev.zellys.nexus.common.translation.TranslationKey.AUTH_LOGGED_IN));
                    if (dev.zellys.nexus.auth.AuthModule.worldManager() != null) {
                        dev.zellys.nexus.auth.AuthModule.worldManager().teleportBack(player);
                    }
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
                    String errorMsg = switch (result) { case LONG_PASSWORD -> plugin.translator().get(errorKey, 32); case LOCKED_OUT -> plugin.translator().get(errorKey, 60); default -> plugin.translator().get(errorKey); };
                    boolean registered = service.hasAccount(player.getUniqueId());
                    sendPayload(player, "auth_status", GSON.toJson(Map.of("authenticated", false, "registered", registered, "error", errorMsg)));
                }
            });
        } catch (Exception e) {
            plugin.getLogger().warning("[HollowKraftBridge] Failed auth submit: " + e.getMessage());
        }
    }

    public void sendHubData(Player player) {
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
                clanData.put("role", clan.owner.equalsIgnoreCase(player.getUniqueId().toString()) ? "Líder" : "Miembro");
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
            for (String mod : List.of("auth", "antibot", "clans", "chat", "tab", "homes", "warps", "inventory", "toolkit", "ban", "jail", "itemedit", "servercontrol", "whitelist")) {
                modulesMap.put(mod, plugin.config().isModuleEnabled(mod));
            }
        }
        boolean guardPresent = Bukkit.getPluginManager().isPluginEnabled("ZellysGuard");
        Object guardApiInstance = null;
        java.lang.reflect.Method moduleEnabledMethod = null;
        if (guardPresent) {
            try {
                for (Class<?> serviceClass : Bukkit.getServicesManager().getKnownServices()) {
                    if (serviceClass.getName().equals("dev.zellys.guard.api.GuardApi")) {
                        org.bukkit.plugin.RegisteredServiceProvider<?> reg = Bukkit.getServicesManager().getRegistration(serviceClass);
                        if (reg != null) {
                            guardApiInstance = reg.getProvider();
                            moduleEnabledMethod = serviceClass.getMethod("moduleEnabled", String.class);
                            break;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        for (String gmod : List.of("claims", "locks", "regions", "stones", "graves", "pvp", "logging", "antixray", "guard")) {
            boolean enabled = guardPresent;
            if (guardPresent && guardApiInstance != null && moduleEnabledMethod != null && !"guard".equals(gmod)) {
                try {
                    enabled = (boolean) moduleEnabledMethod.invoke(guardApiInstance, gmod);
                } catch (Throwable ignored) {
                }
            }
            modulesMap.put("guard_" + gmod, enabled);
            if (!modulesMap.containsKey(gmod)) {
                modulesMap.put(gmod, enabled);
            }
        }
        hubData.put("modules", modulesMap);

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
            instance.plugin.getLogger().warning("[HollowKraftBridge] Failed to send payload: " + e.getMessage());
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
}
