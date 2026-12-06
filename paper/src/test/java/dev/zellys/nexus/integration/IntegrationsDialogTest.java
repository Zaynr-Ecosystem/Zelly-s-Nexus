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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.IntegrationsDialog;
import dev.zellys.nexus.dialog.NexusDialogStyles;
import dev.zellys.nexus.dialog.RecordingDialogBridge;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

final class IntegrationsDialogTest {

    @TempDir
    Path tempDir;

    private RecordingDialogBridge bridge;
    private ZellysNexus plugin;
    private Player player;
    private List<String> sentMessages;
    private Set<String> installedPlugins;

    @BeforeEach
    void setUp() throws Exception {
        resetBukkitServer();
        bridge = new RecordingDialogBridge();
        DialogBridgeFactory.setTestBridge(bridge);
        sentMessages = new ArrayList<>();
        installedPlugins = Set.of("ZellysGuard");

        Plugin dummyPlugin = (Plugin) Proxy.newProxyInstance(
                Plugin.class.getClassLoader(),
                new Class<?>[]{Plugin.class},
                (p, m, args) -> defaultValue(m.getReturnType()));
        PluginManager pluginManager = (PluginManager) Proxy.newProxyInstance(
                PluginManager.class.getClassLoader(),
                new Class<?>[]{PluginManager.class},
                (p, m, args) -> "getPlugin".equals(m.getName()) && args != null && installedPlugins.contains(String.valueOf(args[0]))
                        ? dummyPlugin
                        : defaultValue(m.getReturnType()));

        Server server = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getPluginManager" -> pluginManager;
                    case "getOnlinePlayers" -> Collections.emptyList();
                    case "getLogger" -> Logger.getLogger("IntDialogTest");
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
        loggerField.set(plugin, Logger.getLogger("IntDialogTest"));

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
                (proxy, method, args) -> {
                    if ("sendMessage".equals(method.getName()) && args != null && args.length > 0) {
                        if (args[0] instanceof Component component) {
                            sentMessages.add(PlainTextComponentSerializer.plainText().serialize(component));
                        } else if (args[0] instanceof String text) {
                            sentMessages.add(text);
                        }
                        return null;
                    }
                    return switch (method.getName()) {
                        case "getUniqueId" -> playerId;
                        case "hasPermission" -> true;
                        case "getName" -> "AdminPlayer";
                        case "isOp" -> true;
                        case "getEffectivePermissions" -> Collections.emptySet();
                        case "equals" -> proxy == args[0];
                        default -> defaultValue(method.getReturnType());
                    };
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
    void dialogDisplaysGuardAndMultiverseStatuses() {
        IntegrationsDialog.show(plugin, player, DialogOrigin.ADMIN_MENU);
        RecordingDialogBridge.Invocation inv = bridge.lastInvocation();
        assertNotNull(inv);

        List<DialogButton> actions = inv.actions();
        assertEquals(List.of("perms", "bedrock", "discord", "papi", "guard", "multiverse", "module_settings"),
                actions.stream().map(DialogButton::id).toList());

        DialogButton guardBtn = actions.get(4);
        DialogButton mvBtn = actions.get(5);
        assertEquals(NexusDialogStyles.PASTEL_MINT, guardBtn.label().color());
        assertEquals(NexusDialogStyles.PASTEL_CORAL, mvBtn.label().color());

        guardBtn.onClick().handle(player);
        mvBtn.onClick().handle(player);
        assertTrue(sentMessages.stream().anyMatch(s -> s.contains("ZellysGuard: found")));
        assertTrue(sentMessages.stream().anyMatch(s -> s.contains("Multiverse-Core: not found")));
    }

    @Test
    void subcommandStatusReportsAllEcosystemPluginsAndSuggestsStatus() {
        IntegrationsSubcommand cmd = new IntegrationsSubcommand(plugin);
        CommandSourceStack source = (CommandSourceStack) Proxy.newProxyInstance(
                CommandSourceStack.class.getClassLoader(),
                new Class<?>[]{CommandSourceStack.class},
                (p, m, args) -> "getSender".equals(m.getName()) ? player : defaultValue(m.getReturnType()));

        Collection<String> suggestions = cmd.suggest(source, new String[]{""});
        assertTrue(suggestions.contains("status"));

        cmd.execute(source, new String[]{"status"});
        String joined = String.join("\n", sentMessages);
        assertTrue(joined.contains("LuckPerms: "));
        assertTrue(joined.contains("Floodgate: "));
        assertTrue(joined.contains("PlaceholderAPI: "));
        assertTrue(joined.contains("ZellysGuard: found"));
        assertTrue(joined.contains("Multiverse-Core: not found"));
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
