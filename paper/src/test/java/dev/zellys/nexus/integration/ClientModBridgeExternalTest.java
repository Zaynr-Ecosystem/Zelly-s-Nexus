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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.auth.AuthModule;
import dev.zellys.nexus.auth.AuthService;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.Translator;
import io.papermc.paper.threadedregions.scheduler.EntityScheduler;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

final class ClientModBridgeExternalTest {

    private static final Gson TEST_GSON = new Gson();

    @Test
    void dispatchesPrefixedActionAndCloseToRegisteredHandler() {
        AtomicReference<String> receivedData = new AtomicReference<>();
        AtomicReference<UUID> closedId = new AtomicReference<>();

        ClientModBridge.registerExternalHandler(
            "gd-",
            (p, data) -> receivedData.set(data),
            closedId::set
        );

        UUID id = UUID.randomUUID();
        Player player = (Player) Proxy.newProxyInstance(
            Player.class.getClassLoader(),
            new Class<?>[]{Player.class},
            (p, m, args) -> switch (m.getName()) {
                case "getUniqueId" -> id;
                case "getName" -> "Tester";
                default -> null;
            });

        assertTrue(ClientModBridge.dispatchExternalAction(player, "{\"menuId\":\"gd-1\",\"actionId\":\"a0\"}"));
        assertEquals("{\"menuId\":\"gd-1\",\"actionId\":\"a0\"}", receivedData.get());
        assertFalse(ClientModBridge.dispatchExternalAction(player, "{\"menuId\":\"nx-1\",\"actionId\":\"a0\"}"));

        ClientModBridge.notifyExternalClose(id);
        assertEquals(id, closedId.get());
    }

    @SuppressWarnings("unchecked")
    @Test
    void routesBroadcastHubDataViaOwnerThreadAndSkipsUnauthenticatedPlayers(@TempDir Path tempDir) throws Exception {
        Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Unsafe unsafe = (Unsafe) unsafeField.get(null);
        ZellysNexus nexus = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);

        AuthService authService = new AuthService(new YamlStore(tempDir.resolve("auth.yml")));
        UUID authedId = UUID.randomUUID();
        UUID unauthedId = UUID.randomUUID();
        authService.register(authedId, "127.0.0.1", "Str0ngPass!9", "Authed");
        authService.login(authedId, "127.0.0.1", "Str0ngPass!9", null, null);

        List<Runnable> ownerTasks = new ArrayList<>();
        AtomicInteger unauthedScheduled = new AtomicInteger();
        List<String> authedPayloads = new ArrayList<>();
        List<String> unauthedPayloads = new ArrayList<>();

        EntityScheduler authedScheduler = (EntityScheduler) Proxy.newProxyInstance(
                EntityScheduler.class.getClassLoader(),
                new Class<?>[]{EntityScheduler.class},
                (p, m, args) -> {
                    if ("run".equals(m.getName()) && args != null && args.length >= 2) {
                        Consumer<Object> consumer = (Consumer<Object>) args[1];
                        ownerTasks.add(() -> consumer.accept(null));
                    }
                    return null;
                });
        EntityScheduler unauthedScheduler = (EntityScheduler) Proxy.newProxyInstance(
                EntityScheduler.class.getClassLoader(),
                new Class<?>[]{EntityScheduler.class},
                (p, m, args) -> {
                    if ("run".equals(m.getName())) {
                        unauthedScheduled.incrementAndGet();
                    }
                    return null;
                });

        World world = (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[]{World.class},
                (p, m, args) -> "getName".equals(m.getName()) ? "world" : defaultValue(m.getReturnType()));
        Location loc = new Location(world, 1.0, 64.0, 2.0);
        InetSocketAddress addr = new InetSocketAddress("127.0.0.1", 25565);

        Player authedPlayer = playerStub(authedId, "Authed", addr, world, loc, authedScheduler, authedPayloads);
        Player unauthedPlayer = playerStub(unauthedId, "Unauthed", addr, world, loc, unauthedScheduler, unauthedPayloads);
        Collection<? extends Player> onlinePlayers = List.of(authedPlayer, unauthedPlayer);

        PluginManager pm = (PluginManager) Proxy.newProxyInstance(
                PluginManager.class.getClassLoader(),
                new Class<?>[]{PluginManager.class},
                (p, m, args) -> defaultValue(m.getReturnType()));
        Server server = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getOnlinePlayers" -> onlinePlayers;
                    case "getPluginManager" -> pm;
                    case "isOwnedByCurrentRegion" -> false;
                    default -> defaultValue(m.getReturnType());
                });

        Field pluginServerField = JavaPlugin.class.getDeclaredField("server");
        pluginServerField.setAccessible(true);
        Field bukkitServerField = Bukkit.class.getDeclaredField("server");
        bukkitServerField.setAccessible(true);
        Field authServiceField = AuthModule.class.getDeclaredField("serviceInstance");
        authServiceField.setAccessible(true);
        Field instanceField = ClientModBridge.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        Field enabledPlayersField = ClientModBridge.class.getDeclaredField("enabledPlayers");
        enabledPlayersField.setAccessible(true);

        Object prevPluginServer = pluginServerField.get(nexus);
        Object prevBukkitServer = bukkitServerField.get(null);
        Object prevAuthService = authServiceField.get(null);
        Object prevBridgeInstance = instanceField.get(null);

        try {
            pluginServerField.set(nexus, server);
            bukkitServerField.set(null, server);
            authServiceField.set(null, authService);

            ClientModBridge bridge = new ClientModBridge(nexus);
            instanceField.set(null, bridge);
            ((Set<UUID>) enabledPlayersField.get(bridge)).addAll(List.of(authedId, unauthedId));

            ClientModBridge.broadcastHubData();
            assertEquals(0, unauthedScheduled.get(), "Unauthenticated player must never be queued");
            assertEquals(1, ownerTasks.size(), "Authenticated player must be routed via ThreadRouter.owner");
            assertTrue(authedPayloads.isEmpty(), "Payload must wait for player owner thread");
            assertTrue(unauthedPayloads.isEmpty());

            ownerTasks.remove(0).run();
            assertEquals(1, authedPayloads.size());
            assertTrue(authedPayloads.get(0).contains("hub_data"));
            assertTrue(unauthedPayloads.isEmpty());

            bridge.sendHubData(unauthedPlayer);
            assertTrue(unauthedPayloads.isEmpty(), "Direct sendHubData must drop unauthenticated player");

            // P3: request_hub must route via ThreadRouter.owner instead of running inline off-region
            ownerTasks.clear();
            authedPayloads.clear();
            bridge.onPluginMessageReceived(ClientModBridge.CHANNEL, authedPlayer, encodePacket("request_hub", "{}"));
            assertEquals(1, ownerTasks.size(), "request_hub must be queued via ThreadRouter.owner");
            assertTrue(authedPayloads.isEmpty(), "request_hub must not emit hub_data before owner thread runs");
            ownerTasks.remove(0).run();
            assertEquals(1, authedPayloads.size(), "request_hub must emit hub_data once owner thread executes");
            assertTrue(authedPayloads.get(0).contains("hub_data"));
        } finally {
            instanceField.set(null, prevBridgeInstance);
            authServiceField.set(null, prevAuthService);
            bukkitServerField.set(null, prevBukkitServer);
            pluginServerField.set(nexus, prevPluginServer);
        }
    }

    @Test
    void sendAuthStatusIncludesActiveFlagAndGatesUnauthedPackets(@TempDir Path tempDir) throws Exception {
        Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Unsafe unsafe = (Unsafe) unsafeField.get(null);
        ZellysNexus nexus = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);
        Field translatorField = ZellysNexus.class.getDeclaredField("translator");
        translatorField.setAccessible(true);
        translatorField.set(nexus, new Translator("en"));

        Field authServiceField = AuthModule.class.getDeclaredField("serviceInstance");
        authServiceField.setAccessible(true);
        Field instanceField = ClientModBridge.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        Field pluginServerField = JavaPlugin.class.getDeclaredField("server");
        pluginServerField.setAccessible(true);
        Field bukkitServerField = Bukkit.class.getDeclaredField("server");
        bukkitServerField.setAccessible(true);

        Object prevAuthService = authServiceField.get(null);
        Object prevBridgeInstance = instanceField.get(null);
        Object prevPluginServer = pluginServerField.get(nexus);
        Object prevBukkitServer = bukkitServerField.get(null);

        PluginManager pm = (PluginManager) Proxy.newProxyInstance(
                PluginManager.class.getClassLoader(),
                new Class<?>[]{PluginManager.class},
                (p, m, args) -> defaultValue(m.getReturnType()));
        Server server = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getPluginManager" -> pm;
                    case "getOnlinePlayers" -> List.of();
                    case "getTPS" -> new double[]{20.0};
                    case "isOwnedByCurrentRegion" -> true;
                    default -> defaultValue(m.getReturnType());
                });

        World world = (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[]{World.class},
                (p, m, args) -> "getName".equals(m.getName()) ? "world" : defaultValue(m.getReturnType()));
        Location loc = new Location(world, 0.0, 64.0, 0.0);
        InetSocketAddress addr = new InetSocketAddress("127.0.0.1", 25565);

        List<byte[]> outgoing = new ArrayList<>();
        UUID playerId = UUID.randomUUID();
        Player player = (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getUniqueId" -> playerId;
                    case "getName" -> "Tester";
                    case "isOnline" -> true;
                    case "getAddress" -> addr;
                    case "getWorld" -> world;
                    case "getLocation" -> loc;
                    case "getListeningPluginChannels" -> java.util.Set.of(dev.zellys.nexus.integration.ClientModBridge.CHANNEL);
                    case "sendPluginMessage" -> {
                        if (args != null && args.length >= 3 && args[2] instanceof byte[] bytes) {
                            outgoing.add(bytes);
                        }
                        yield null;
                    }
                    default -> defaultValue(m.getReturnType());
                });

        AtomicInteger externalCalls = new AtomicInteger();
        ClientModBridge.registerExternalHandler("gate-", (p, d) -> externalCalls.incrementAndGet(), null);

        try {
            pluginServerField.set(nexus, server);
            bukkitServerField.set(null, server);
            ClientModBridge bridge = new ClientModBridge(nexus);
            instanceField.set(null, bridge);

            // AuthModule disabled: hello must emit auth_status with active=false, authenticated=true, registered=false
            authServiceField.set(null, null);
            bridge.onPluginMessageReceived(ClientModBridge.CHANNEL, player, encodePacket("hello", "{\"mode\":\"custom\"}"));
            JsonObject inactiveAuth = lastPacketJson(outgoing, "auth_status");
            assertFalse(inactiveAuth.get("active").getAsBoolean());
            assertTrue(inactiveAuth.get("authenticated").getAsBoolean());
            assertFalse(inactiveAuth.get("registered").getAsBoolean());

            // AuthModule active, unregistered & unauthenticated: hello emits active=true, authenticated=false, registered=false
            AuthService authService = new AuthService(new YamlStore(tempDir.resolve("auth-gate.yml")));
            authServiceField.set(null, authService);
            outgoing.clear();
            bridge.onPluginMessageReceived(ClientModBridge.CHANNEL, player, encodePacket("hello", "{\"mode\":\"custom\"}"));
            JsonObject activeAuth = lastPacketJson(outgoing, "auth_status");
            assertTrue(activeAuth.get("active").getAsBoolean());
            assertFalse(activeAuth.get("authenticated").getAsBoolean());
            assertFalse(activeAuth.get("registered").getAsBoolean());

            // Unauthenticated player's request_hub and action must be dropped with unauthenticated error
            outgoing.clear();
            bridge.onPluginMessageReceived(ClientModBridge.CHANNEL, player, encodePacket("request_hub", "{}"));
            assertEquals("unauthenticated", lastPacketJson(outgoing, "error").get("code").getAsString());
            assertFalse(hasPacketType(outgoing, "hub_data"));

            outgoing.clear();
            bridge.onPluginMessageReceived(ClientModBridge.CHANNEL, player, encodePacket("action", "{\"menuId\":\"gate-1\",\"actionId\":\"a0\"}"));
            assertEquals("unauthenticated", lastPacketJson(outgoing, "error").get("code").getAsString());
            assertEquals(0, externalCalls.get());
            assertTrue(hasPacketType(outgoing, "close"), "a menu that ignores clicks must close");
            assertFalse(lastPacketJson(outgoing, "auth_status").get("authenticated").getAsBoolean());

            // Once authenticated, request_hub emits hub_data and action dispatches
            authService.register(playerId, "127.0.0.1", "Str0ngPass!9", "Tester");
            authService.login(playerId, "127.0.0.1", "Str0ngPass!9", null, null);
            outgoing.clear();
            bridge.onPluginMessageReceived(ClientModBridge.CHANNEL, player, encodePacket("request_hub", "{}"));
            assertTrue(hasPacketType(outgoing, "hub_data"));
            bridge.onPluginMessageReceived(ClientModBridge.CHANNEL, player, encodePacket("action", "{\"menuId\":\"gate-1\",\"actionId\":\"a0\"}"));
            assertEquals(1, externalCalls.get());
        } finally {
            instanceField.set(null, prevBridgeInstance);
            authServiceField.set(null, prevAuthService);
            bukkitServerField.set(null, prevBukkitServer);
            pluginServerField.set(nexus, prevPluginServer);
        }
    }

    @Test
    void negotiatesProfileOnHelloUpdatesLiveAndAppliesClientModApi(@TempDir Path tempDir) throws Exception {
        Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Unsafe unsafe = (Unsafe) unsafeField.get(null);
        ZellysNexus nexus = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);

        Field configField = ZellysNexus.class.getDeclaredField("config");
        configField.setAccessible(true);
        Field instanceField = ClientModBridge.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        Field authServiceField = AuthModule.class.getDeclaredField("serviceInstance");
        authServiceField.setAccessible(true);
        Field pluginServerField = JavaPlugin.class.getDeclaredField("server");
        pluginServerField.setAccessible(true);
        Field bukkitServerField = Bukkit.class.getDeclaredField("server");
        bukkitServerField.setAccessible(true);

        Object prevConfig = configField.get(nexus);
        Object prevBridgeInstance = instanceField.get(null);
        Object prevAuthService = authServiceField.get(null);
        Object prevPluginServer = pluginServerField.get(nexus);
        Object prevBukkitServer = bukkitServerField.get(null);

        org.bukkit.configuration.file.YamlConfiguration rootYaml = new org.bukkit.configuration.file.YamlConfiguration();
        dev.zellys.nexus.config.NexusConfig initialCfg = dev.zellys.nexus.config.NexusConfig.load(tempDir.toFile(), rootYaml);

        List<byte[]> outgoing = new ArrayList<>();
        UUID playerId = UUID.randomUUID();
        World world = (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[]{World.class},
                (p, m, args) -> "getName".equals(m.getName()) ? "world" : defaultValue(m.getReturnType()));
        Location loc = new Location(world, 0.0, 64.0, 0.0);
        InetSocketAddress addr = new InetSocketAddress("127.0.0.1", 25565);
        EntityScheduler scheduler = (EntityScheduler) Proxy.newProxyInstance(
                EntityScheduler.class.getClassLoader(),
                new Class<?>[]{EntityScheduler.class},
                (p, m, args) -> {
                    if ("run".equals(m.getName()) && args != null && args.length >= 2 && args[1] instanceof Consumer<?> c) {
                        ((Consumer<Object>) c).accept(null);
                        return null;
                    }
                    return defaultValue(m.getReturnType());
                });
        Player player = (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getUniqueId" -> playerId;
                    case "getName" -> "Tester";
                    case "isOnline" -> true;
                    case "getAddress" -> addr;
                    case "getWorld" -> world;
                    case "getLocation" -> loc;
                    case "getScheduler" -> scheduler;
                    case "getListeningPluginChannels" -> java.util.Set.of(dev.zellys.nexus.integration.ClientModBridge.CHANNEL);
                    case "sendPluginMessage" -> {
                        if (args != null && args.length >= 3 && args[2] instanceof byte[] bytes) {
                            outgoing.add(bytes);
                        }
                        yield null;
                    }
                    default -> defaultValue(m.getReturnType());
                });
        Server server = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getOnlinePlayers" -> List.of(player);
                    default -> defaultValue(m.getReturnType());
                });

        try {
            configField.set(nexus, initialCfg);
            pluginServerField.set(nexus, server);
            bukkitServerField.set(null, server);
            authServiceField.set(null, null);
            ClientModBridge bridge = new ClientModBridge(nexus);
            instanceField.set(null, bridge);

            bridge.onPluginMessageReceived(
                    ClientModBridge.CHANNEL,
                    player,
                    encodePacket("hello", "{\"protocol\":\"ui/v1\",\"version\":\"0.1.0-alpha\",\"mode\":\"custom\",\"features\":[\"ui_menus\",\"hub\",\"future_unknown\"]}")
            );
            JsonObject welcome = lastPacketJson(outgoing, "welcome");
            assertEquals("consumer", welcome.get("profile").getAsString());
            assertTrue(welcome.getAsJsonArray("features").toString().contains("ui_menus"));
            assertFalse(welcome.getAsJsonArray("features").toString().contains("future_unknown"));
            assertTrue(ClientModBridge.prefersModMenus(playerId));

            dev.zellys.nexus.api.NexusApiImpl api = new dev.zellys.nexus.api.NexusApiImpl(nexus);
            assertEquals("consumer", api.clientmodEnvironment().profileId());
            outgoing.clear();
            api.activateClientMod(dev.zellys.nexus.api.ClientModEnvironment.clientmodDefault());
            assertEquals("clientmod", api.clientmodEnvironment().profileId());
            JsonObject apiPush = lastPacketJson(outgoing, "profile_update");
            assertEquals("clientmod", apiPush.get("profile").getAsString());

            rootYaml.set("clientmod.profile", "consumer");
            rootYaml.set("clientmod.features.ui_menus", false);
            configField.set(nexus, dev.zellys.nexus.config.NexusConfig.load(tempDir.toFile(), rootYaml));
            api.activateClientMod(null);
            outgoing.clear();
            ClientModBridge.broadcastProfileState();
            JsonObject reloadPush = lastPacketJson(outgoing, "profile_update");
            assertEquals("consumer", reloadPush.get("profile").getAsString());
            assertFalse(reloadPush.getAsJsonArray("features").toString().contains("ui_menus"));
            assertFalse(ClientModBridge.prefersModMenus(playerId));
        } finally {
            instanceField.set(null, prevBridgeInstance);
            authServiceField.set(null, prevAuthService);
            bukkitServerField.set(null, prevBukkitServer);
            pluginServerField.set(nexus, prevPluginServer);
            configField.set(nexus, prevConfig);
        }
    }

    private static byte[] encodePacket(String type, String data) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeTestUtf(out, ClientModBridge.SUBPROTOCOL);
        writeTestUtf(out, type);
        writeTestUtf(out, data);
        return out.toByteArray();
    }

    private static void writeTestUtf(ByteArrayOutputStream out, String s) throws Exception {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        int val = bytes.length;
        while ((val & -128) != 0) {
            out.write((val & 127) | 128);
            val >>>= 7;
        }
        out.write(val);
        out.write(bytes);
    }

    private static String readTestUtf(ByteArrayInputStream in) throws Exception {
        int value = 0;
        int shift = 0;
        int b;
        while (((b = in.read()) & 128) != 0) {
            value |= (b & 127) << shift;
            shift += 7;
        }
        value |= (b & 127) << shift;
        return new String(in.readNBytes(value), StandardCharsets.UTF_8);
    }

    private static JsonObject lastPacketJson(List<byte[]> packets, String expectedType) throws Exception {
        JsonObject match = null;
        for (byte[] packet : packets) {
            ByteArrayInputStream in = new ByteArrayInputStream(packet);
            String sub = readTestUtf(in);
            String type = readTestUtf(in);
            String data = readTestUtf(in);
            if (ClientModBridge.SUBPROTOCOL.equals(sub) && expectedType.equals(type)) {
                match = TEST_GSON.fromJson(data, JsonObject.class);
            }
        }
        assertTrue(match != null, "Expected packet of type " + expectedType);
        return match;
    }

    private static boolean hasPacketType(List<byte[]> packets, String expectedType) throws Exception {
        for (byte[] packet : packets) {
            ByteArrayInputStream in = new ByteArrayInputStream(packet);
            String sub = readTestUtf(in);
            String type = readTestUtf(in);
            readTestUtf(in);
            if (ClientModBridge.SUBPROTOCOL.equals(sub) && expectedType.equals(type)) {
                return true;
            }
        }
        return false;
    }

    private static Player playerStub(
            UUID id,
            String name,
            InetSocketAddress addr,
            World world,
            Location loc,
            EntityScheduler scheduler,
            List<String> sentPayloads) {
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getUniqueId" -> id;
                    case "getName" -> name;
                    case "isOnline" -> true;
                    case "getAddress" -> addr;
                    case "getWorld" -> world;
                    case "getLocation" -> loc;
                    case "getScheduler" -> scheduler;
                    case "getListeningPluginChannels" -> java.util.Set.of(dev.zellys.nexus.integration.ClientModBridge.CHANNEL);
                    case "sendPluginMessage" -> {
                        if (args != null && args.length >= 3 && args[2] instanceof byte[] bytes) {
                            sentPayloads.add(new String(bytes, StandardCharsets.UTF_8));
                        }
                        yield null;
                    }
                    default -> defaultValue(m.getReturnType());
                });
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0d;
        return null;
    }
}
