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
import dev.zellys.nexus.jail.JailDialog;
import dev.zellys.nexus.jail.JailService;
import dev.zellys.nexus.motd.MotdDialog;
import dev.zellys.nexus.motd.MotdService;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

final class C03DialogsParityTest {

    @TempDir
    Path tempDir;

    private RecordingDialogBridge bridge;
    private ZellysNexus plugin;
    private Player player;

    @BeforeEach
    void setUp() throws Exception {
        resetBukkitServer();

        bridge = new RecordingDialogBridge();
        DialogBridgeFactory.setTestBridge(bridge);

        PluginManager pluginManager = (PluginManager) Proxy.newProxyInstance(
                PluginManager.class.getClassLoader(),
                new Class<?>[]{PluginManager.class},
                (p, m, args) -> defaultValue(m.getReturnType()));
        World world = (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[]{World.class},
                (p, m, args) -> "getName".equals(m.getName()) ? "world" : defaultValue(m.getReturnType()));
        Location loc = new Location(world, 0.0, 64.0, 0.0);

        Server server = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getOnlinePlayers" -> Collections.emptyList();
                    case "getWhitelistedPlayers" -> Collections.emptySet();
                    case "getPluginManager" -> pluginManager;
                    case "getLogger" -> Logger.getLogger("C03Test");
                    case "getName" -> "TestServer";
                    case "getVersion" -> "1.0.0";
                    default -> defaultValue(m.getReturnType());
                });
        setBukkitServer(server);

        Field f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        Unsafe unsafe = (Unsafe) f.get(null);
        plugin = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);

        Field translatorField = ZellysNexus.class.getDeclaredField("translator");
        translatorField.setAccessible(true);
        translatorField.set(plugin, new Translator("en"));

        Field dataFolderField = JavaPlugin.class.getDeclaredField("dataFolder");
        dataFolderField.setAccessible(true);
        dataFolderField.set(plugin, tempDir.toFile());

        Field loggerField = JavaPlugin.class.getDeclaredField("logger");
        loggerField.setAccessible(true);
        loggerField.set(plugin, Logger.getLogger("C03Test"));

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

        UUID playerId = UUID.randomUUID();
        player = (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> playerId;
                    case "hasPermission" -> true;
                    case "getName" -> "AdminPlayer";
                    case "isOp" -> true;
                    case "getLocation" -> loc;
                    case "getEffectivePermissions" -> Collections.emptySet();
                    case "equals" -> proxy == args[0];
                    default -> defaultValue(method.getReturnType());
                });
    }

    @AfterEach
    void tearDown() {
        DialogBridgeFactory.setTestBridge(null);
        if (bridge != null) {
            bridge.clear();
        }
        resetBukkitServer();
    }

    @Test
    void motdDialogListsPresetsAndIconsAndOpensManualInput() throws Exception {
        Path motdDir = tempDir.resolve("modules/community/motd");
        Files.createDirectories(motdDir.resolve("icons"));
        Files.writeString(motdDir.resolve("config.yml"), """
                line-1: "<gray>Default"
                line-2: "<gray>Line 2"
                presets:
                  maintenance:
                    line-1: "<red>Maintenance"
                    line-2: "<gray>Back soon"
                  welcome:
                    line-1: "<green>Welcome"
                    line-2: "<yellow>Online"
                """);
        Files.write(motdDir.resolve("icons/alpha.png"), new byte[0]);
        Files.write(motdDir.resolve("icons/beta.png"), new byte[0]);

        MotdService service = new MotdService(plugin);
        MotdDialog.show(plugin, player, service, DialogOrigin.NONE);
        RecordingDialogBridge.Invocation inv = bridge.lastInvocation();
        assertEquals(List.of("line1", "line2", "presets", "icon", "preview", "module_settings"),
                inv.actions().stream().map(DialogButton::id).toList());

        bridge.clear();
        inv.actions().get(2).onClick().handle(player);
        RecordingDialogBridge.Invocation presetsInv = bridge.lastInvocation();
        assertEquals("multi_action_entries", presetsInv.type());
        assertEquals(List.of("preset_maintenance", "preset_welcome"),
                presetsInv.actions().stream().map(DialogButton::id).toList());

        bridge.clear();
        presetsInv.actions().get(0).onClick().handle(player);
        assertEquals("<red>Maintenance", service.line1());
        assertEquals("<gray>Back soon", service.line2());

        RecordingDialogBridge.Invocation reopened = bridge.lastInvocation();
        bridge.clear();
        reopened.actions().get(3).onClick().handle(player);
        RecordingDialogBridge.Invocation iconsInv = bridge.lastInvocation();
        List<String> iconIds = iconsInv.actions().stream().map(DialogButton::id).toList();
        assertEquals(3, iconIds.size());
        assertTrue(iconIds.containsAll(List.of("icon_alpha.png", "icon_beta.png")));
        assertEquals("manual_icon", iconIds.get(2));

        bridge.clear();
        iconsInv.actions().get(2).onClick().handle(player);
        RecordingDialogBridge.Invocation iconInput = bridge.lastInvocation();
        assertEquals("value_input", iconInput.type());
        assertEquals("icon_file", iconInput.textField().key());
    }

    @Test
    void jailDialogExposeFullActionButtonsAndPrompts() {
        JailService jailService = new JailService(plugin);
        JailDialog.show(plugin, player, jailService, DialogOrigin.NONE);
        RecordingDialogBridge.Invocation jailInv = bridge.lastInvocation();
        assertEquals(List.of("create", "jailed", "unjail", "jail_player", "del_cell", "list", "module_settings"),
                jailInv.actions().stream().map(DialogButton::id).toList());

        bridge.clear();
        jailInv.actions().get(3).onClick().handle(player);
        assertEquals("value_input", bridge.lastInvocation().type());
        assertEquals("jail_args", bridge.lastInvocation().textField().key());

        bridge.clear();
        jailInv.actions().get(4).onClick().handle(player);
        assertEquals("value_input", bridge.lastInvocation().type());
        assertEquals("jail_name", bridge.lastInvocation().textField().key());
    }

    private static void setBukkitServer(Server server) {
        try {
            Field serverField = Bukkit.class.getDeclaredField("server");
            serverField.setAccessible(true);
            serverField.set(null, server);
        } catch (Throwable ignored) {
        }
    }

    private static void resetBukkitServer() {
        setBukkitServer(null);
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0d;
        return null;
    }
}
