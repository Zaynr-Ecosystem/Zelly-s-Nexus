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
package dev.zellys.nexus.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.Translator;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

final class NexusDialogScreensTest {

    private RecordingDialogBridge bridge;
    private ZellysNexus plugin;
    private Player player;
    private Server server;

    @BeforeEach
    void setUp() throws Exception {
        resetBukkitServer();

        bridge = new RecordingDialogBridge();
        DialogBridgeFactory.setTestBridge(bridge);

        Scoreboard scoreboard = (Scoreboard) Proxy.newProxyInstance(
                Scoreboard.class.getClassLoader(),
                new Class<?>[]{Scoreboard.class},
                (p, m, args) -> {
                    if ("getTeams".equals(m.getName())) return Collections.emptySet();
                    return defaultValue(m.getReturnType());
                });

        ScoreboardManager scoreboardManager = (ScoreboardManager) Proxy.newProxyInstance(
                ScoreboardManager.class.getClassLoader(),
                new Class<?>[]{ScoreboardManager.class},
                (p, m, args) -> {
                    if ("getMainScoreboard".equals(m.getName())) return scoreboard;
                    return defaultValue(m.getReturnType());
                });

        PluginManager pluginManager = (PluginManager) Proxy.newProxyInstance(
                PluginManager.class.getClassLoader(),
                new Class<?>[]{PluginManager.class},
                (p, m, args) -> defaultValue(m.getReturnType()));

        server = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (p, m, args) -> {
                    switch (m.getName()) {
                        case "getScoreboardManager" -> {
                            return scoreboardManager;
                        }
                        case "getOnlinePlayers" -> {
                            return Collections.emptyList();
                        }
                        case "getPluginManager" -> {
                            return pluginManager;
                        }
                        case "getLogger" -> {
                            return Logger.getLogger("NexusDialogTest");
                        }
                        case "getName" -> {
                            return "TestServer";
                        }
                        case "getVersion" -> {
                            return "1.0.0";
                        }
                        default -> {
                            return defaultValue(m.getReturnType());
                        }
                    }
                });

        Field f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        Unsafe unsafe = (Unsafe) f.get(null);
        plugin = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);

        Field translatorField = ZellysNexus.class.getDeclaredField("translator");
        translatorField.setAccessible(true);
        translatorField.set(plugin, new Translator("en"));

        Field serverField = JavaPlugin.class.getDeclaredField("server");
        serverField.setAccessible(true);
        serverField.set(plugin, server);

        PluginDescriptionFile description = new PluginDescriptionFile("ZellysNexus", "0.1.0", "dev.zellys.nexus.ZellysNexus");
        Field descField = JavaPlugin.class.getDeclaredField("description");
        descField.setAccessible(true);
        descField.set(plugin, description);
        Field metaField = JavaPlugin.class.getDeclaredField("pluginMeta");
        metaField.setAccessible(true);
        metaField.set(plugin, description);

        player = fakePlayer(Set.of("zn.admin", "zn.admin.reload", "zn.antibot.admin"));
    }

    @AfterEach
    void tearDown() throws Exception {
        DialogBridgeFactory.setTestBridge(null);
        bridge.clear();
        resetBukkitServer();
    }

    private static void resetBukkitServer() {
        try {
            Field serverField = Bukkit.class.getDeclaredField("server");
            serverField.setAccessible(true);
            serverField.set(null, null);
        } catch (Throwable ignored) {
        }
    }

    @Test
    void testJoinMenuDialogShowsMultiAction() {
        JoinMenuDialog.show(plugin, player, DialogOrigin.ROOT_MENU);

        RecordingDialogBridge.Invocation inv = bridge.lastInvocation();
        assertNotNull(inv, "Dialog invocation must not be null");
        assertEquals("multi_action_entries", inv.type());

        String plainTitle = PlainTextComponentSerializer.plainText().serialize(inv.title());
        assertTrue(plainTitle.toLowerCase().contains("join"), "Title should mention join");

        List<DialogButton> actions = inv.actions();
        assertEquals(4, actions.size(), "Should have unique, channels, test buttons plus settings");
        assertEquals("unique", actions.get(0).id());
        assertEquals("channels", actions.get(1).id());
        assertEquals("test", actions.get(2).id());

        assertNotNull(inv.exitButton(), "Exit back button should be present");
    }

    @Test
    void testUpdaterMenuDialogShowsMultiAction() {
        UpdaterMenuDialog.show(plugin, player, DialogOrigin.ADMIN_MENU);

        RecordingDialogBridge.Invocation inv = bridge.lastInvocation();
        assertNotNull(inv, "Dialog invocation must not be null");
        assertEquals("multi_action_entries", inv.type());

        String plainTitle = PlainTextComponentSerializer.plainText().serialize(inv.title());
        assertTrue(plainTitle.toLowerCase().contains("update"), "Title should mention update");

        List<DialogButton> actions = inv.actions();
        assertEquals(3, actions.size(), "Should have check and repo buttons plus settings");
        assertEquals("check", actions.get(0).id());
        assertEquals("repo", actions.get(1).id());

        assertNotNull(inv.exitButton(), "Exit back button should be present");
    }

    @Test
    void testAntibotDialogShowsMultiAction() {
        AntibotDialog.show(plugin, player, DialogOrigin.ADMIN_MENU);

        RecordingDialogBridge.Invocation inv = bridge.lastInvocation();
        assertNotNull(inv, "Dialog invocation must not be null");
        assertEquals("multi_action_entries", inv.type());

        String plainTitle = PlainTextComponentSerializer.plainText().serialize(inv.title());
        assertTrue(plainTitle.toLowerCase().contains("antibot"), "Title should mention antibot");

        List<DialogButton> actions = inv.actions();
        assertEquals(4, actions.size(), "Should have panic, blocked, status buttons plus settings");
        assertEquals("status", actions.get(0).id());
        assertEquals("blocked", actions.get(1).id());
        assertEquals("panic", actions.get(2).id());

        assertNotNull(inv.exitButton(), "Exit back button should be present");
    }

    @Test
    void testTabDialogShowsMultiAction() {
        TabDialog.show(plugin, player, DialogOrigin.ADMIN_MENU);

        RecordingDialogBridge.Invocation inv = bridge.lastInvocation();
        assertNotNull(inv, "Dialog invocation must not be null");
        assertEquals("multi_action_entries", inv.type());

        String plainTitle = PlainTextComponentSerializer.plainText().serialize(inv.title());
        assertTrue(plainTitle.toLowerCase().contains("tab"), "Title should mention tab");

        List<DialogButton> actions = inv.actions();
        assertTrue(actions.size() >= 2, "Should have at least toggle and info buttons");
        assertEquals("toggle", actions.get(0).id());
        assertEquals("reload", actions.get(1).id());
        assertEquals("info", actions.get(2).id());

        assertNotNull(inv.exitButton(), "Exit back button should be present");
    }

    @Test
    void testIntegrationsDialogShowsMultiAction() {
        IntegrationsDialog.show(plugin, player, DialogOrigin.ADMIN_MENU);

        RecordingDialogBridge.Invocation inv = bridge.lastInvocation();
        assertNotNull(inv, "Dialog invocation must not be null");
        assertEquals("multi_action_entries", inv.type());

        String plainTitle = PlainTextComponentSerializer.plainText().serialize(inv.title());
        assertTrue(plainTitle.toLowerCase().contains("integration"), "Title should mention integrations");

        List<DialogButton> actions = inv.actions();
        assertEquals(7, actions.size(), "Should have perms, bedrock, discord, papi, guard, multiverse buttons plus settings");
        assertEquals("perms", actions.get(0).id());
        assertEquals("bedrock", actions.get(1).id());
        assertEquals("discord", actions.get(2).id());
        assertEquals("papi", actions.get(3).id());
        assertEquals("guard", actions.get(4).id());
        assertEquals("multiverse", actions.get(5).id());

        assertNotNull(inv.exitButton(), "Exit back button should be present");
    }

    private static Player fakePlayer(Set<String> permissions) {
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("hasPermission")) {
                        return permissions.contains(args[0]);
                    }
                    if (method.getName().equals("getName")) {
                        return "AdminPlayer";
                    }
                    if (method.getName().equals("isOp")) {
                        return true;
                    }
                    if (method.getName().equals("toString")) {
                        return "AdminPlayer";
                    }
                    if (method.getName().equals("hashCode")) {
                        return 1;
                    }
                    if (method.getName().equals("equals")) {
                        return proxy == args[0];
                    }
                    return defaultValue(method.getReturnType());
                });
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0d;
        if (type == float.class) return 0.0f;
        if (type == short.class) return (short) 0;
        if (type == byte.class) return (byte) 0;
        if (type == char.class) return (char) 0;
        return null;
    }
}
