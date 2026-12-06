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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.homes.HomeRecord;
import dev.zellys.nexus.homes.HomesDialog;
import dev.zellys.nexus.homes.HomesService;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

final class HomesAndPrankDialogTest {

    @TempDir
    Path tempDir;

    private RecordingDialogBridge bridge;
    private ZellysNexus plugin;
    private Player player;
    private UUID playerId;
    private List<String> commandsRun;
    private Location playerLocation;

    // Strong reference: Location keeps its world weakly, so a local proxy can be collected mid-test.
    private World world;

    @BeforeEach
    void setUp() throws Exception {
        resetBukkitServer();

        bridge = new RecordingDialogBridge();
        DialogBridgeFactory.setTestBridge(bridge);
        commandsRun = new ArrayList<>();

        Scoreboard scoreboard = (Scoreboard) Proxy.newProxyInstance(
                Scoreboard.class.getClassLoader(),
                new Class<?>[]{Scoreboard.class},
                (p, m, args) -> "getTeams".equals(m.getName()) ? Collections.emptySet() : defaultValue(m.getReturnType()));
        ScoreboardManager scoreboardManager = (ScoreboardManager) Proxy.newProxyInstance(
                ScoreboardManager.class.getClassLoader(),
                new Class<?>[]{ScoreboardManager.class},
                (p, m, args) -> "getMainScoreboard".equals(m.getName()) ? scoreboard : defaultValue(m.getReturnType()));
        PluginManager pluginManager = (PluginManager) Proxy.newProxyInstance(
                PluginManager.class.getClassLoader(),
                new Class<?>[]{PluginManager.class},
                (p, m, args) -> defaultValue(m.getReturnType()));
        world = (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[]{World.class},
                (p, m, args) -> "getName".equals(m.getName()) ? "world" : defaultValue(m.getReturnType()));
        playerLocation = new Location(world, 42.0, 70.0, -10.0, 90.0f, 0.0f);

        Server server = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getScoreboardManager" -> scoreboardManager;
                    case "getOnlinePlayers" -> Collections.emptyList();
                    case "getPluginManager" -> pluginManager;
                    case "getLogger" -> Logger.getLogger("HomesPrankTest");
                    case "getName" -> "TestServer";
                    case "getVersion" -> "1.0.0";
                    default -> defaultValue(m.getReturnType());
                });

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
        loggerField.set(plugin, Logger.getLogger("HomesPrankTest"));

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

        playerId = UUID.randomUUID();
        player = fakePlayer(playerId, Set.of("zn.admin"));
    }

    @AfterEach
    void tearDown() {
        dev.zellys.nexus.integration.ClientModBridge.activateClientMod(null, null);
        DialogBridgeFactory.setTestBridge(null);
        if (bridge != null) {
            bridge.clear();
        }
        resetBukkitServer();
    }

    @Test
    void homesListShowsBreadcrumbIconAndHomeButton() {
        HomesDialog.show(plugin, player, new HomesService(plugin), DialogOrigin.NONE);
        RecordingDialogBridge.Invocation inv = bridge.lastInvocation();
        assertNotNull(inv);
        Translator t = plugin.translator();
        String expected = t.get(TranslationKey.DIALOG_HOME) + " > " + t.get(TranslationKey.MENU_TELEPORT) + " > " + t.get(TranslationKey.HOMES_DIALOG_TITLE);
        assertEquals(expected, PlainTextComponentSerializer.plainText().serialize(inv.entryBody().get(0).text()));
        assertEquals(org.bukkit.Material.RED_BED, inv.entryBody().get(1).icon());
        assertTrue(inv.actions().stream().noneMatch(a -> a.id().equals("nav_home")), "no Home button in the footer");
    }

    @Test
    void moduleSettingsButtonShowsOnlyToAdmins() {
        java.util.function.Function<Boolean, Player> viewer = admin -> (Player) java.lang.reflect.Proxy.newProxyInstance(
            Player.class.getClassLoader(), new Class<?>[] {Player.class},
            (proxy, method, args) -> "hasPermission".equals(method.getName()) ? admin : null);
        List<DialogButton> none = List.of();
        assertTrue(DialogChrome.withSettings(plugin, viewer.apply(false), "tab", none, () -> {}).isEmpty());
        List<DialogButton> admin = DialogChrome.withSettings(plugin, viewer.apply(true), "tab", none, () -> {});
        assertEquals(List.of(DialogChrome.SETTINGS_ID), admin.stream().map(DialogButton::id).toList());
        assertNotNull(admin.get(0).tooltip());
    }

    @Test
    void framedBodyStartsWithBreadcrumbAndTurnsTheFirstLineIntoTheIcon() {
        Translator t = plugin.translator();
        List<DialogBodyEntry> body = DialogChrome.framed(t, TranslationKey.DIALOG_TAB_TITLE, org.bukkit.Material.NAME_TAG, List.of(
            DialogBodyEntry.text(net.kyori.adventure.text.Component.text("first")),
            DialogBodyEntry.text(net.kyori.adventure.text.Component.text("second"))));
        assertEquals(3, body.size());
        assertEquals(t.get(TranslationKey.DIALOG_HOME) + " > " + t.get(TranslationKey.DIALOG_TAB_TITLE),
            PlainTextComponentSerializer.plainText().serialize(body.get(0).text()));
        assertEquals(org.bukkit.Material.NAME_TAG, body.get(1).icon());
        assertEquals("first", PlainTextComponentSerializer.plainText().serialize(body.get(1).text()));
        assertNull(body.get(2).icon());
    }

    @Test
    void homesActionsIncludeRelocateAndDeleteConfirmation() {
        HomesService service = new HomesService(plugin);
        HomeRecord initial = new HomeRecord("base", "world", 1.0, 64.0, 1.0, 0.0f, 0.0f, false);

        HomesDialog.showHomeActions(plugin, player, service, initial, DialogOrigin.NONE);
        RecordingDialogBridge.Invocation actionsInv = bridge.lastInvocation();
        assertNotNull(actionsInv);
        List<String> ids = actionsInv.actions().stream().map(DialogButton::id).toList();
        assertEquals(List.of("tp", "rename", "relocate", "public", "del"), ids);
        assertTrue(actionsInv.actions().stream().allMatch(b -> b.tooltip() != null));

        bridge.clear();
        actionsInv.actions().get(1).onClick().handle(player);
        RecordingDialogBridge.Invocation renameInv = bridge.lastInvocation();
        assertNotNull(renameInv);
        assertEquals("value_input", renameInv.type());
        assertEquals("new_name", renameInv.textField().key());

        DialogButton relocateBtn = actionsInv.actions().get(2);
        bridge.clear();
        relocateBtn.onClick().handle(player);

        HomeRecord updated = service.getHome(playerId, "base");
        assertNotNull(updated);
        assertEquals(42.0, updated.x());
        assertEquals(70.0, updated.y());
        assertEquals(-10.0, updated.z());

        RecordingDialogBridge.Invocation reopened = bridge.lastInvocation();
        assertNotNull(reopened);
        String bodyText = PlainTextComponentSerializer.plainText().serialize(reopened.entryBody().get(0).text());
        assertTrue(bodyText.contains("42, 70, -10"));

        DialogButton delBtn = reopened.actions().get(4);
        bridge.clear();
        delBtn.onClick().handle(player);

        RecordingDialogBridge.Invocation confirmInv = bridge.lastInvocation();
        assertNotNull(confirmInv);
        assertEquals(List.of("confirm_del"), confirmInv.actions().stream().map(DialogButton::id).toList());
        assertEquals("back", confirmInv.exitButton().id());

        bridge.clear();
        confirmInv.exitButton().onClick().handle(player);
        assertNotNull(service.getHome(playerId, "base"));

        RecordingDialogBridge.Invocation backToActions = bridge.lastInvocation();
        assertNotNull(backToActions);
        bridge.clear();
        backToActions.actions().get(4).onClick().handle(player);
        DialogButton confirmDel = bridge.lastInvocation().actions().get(0);
        confirmDel.onClick().handle(player);
        assertNull(service.getHome(playerId, "base"));
    }

    @Test
    void prankDialogListsLevelsOneThroughSixWithoutInventoryMenu() {
        PrankDialog.show(plugin, player, DialogOrigin.ROOT_MENU);
        assertNull(bridge.lastInvocation(), "PrankDialog must stay disabled when Client mod mode is off");

        dev.zellys.nexus.integration.ClientModBridge.activateClientMod(plugin, dev.zellys.nexus.api.ClientModEnvironment.clientmodDefault());
        PrankDialog.show(plugin, player, DialogOrigin.ROOT_MENU);
        RecordingDialogBridge.Invocation inv = bridge.lastInvocation();
        assertNotNull(inv);

        List<String> ids = inv.actions().stream().map(DialogButton::id).toList();
        assertEquals(List.of("level_1", "level_2", "level_3", "level_4", "level_5", "level_5_5", "level_6", "prank_worlds"), ids);
        assertFalse(ids.contains("inventory_menu"));

        inv.actions().get(5).onClick().handle(player);
        inv.actions().get(6).onClick().handle(player);
        assertTrue(commandsRun.contains("zn prank AdminPlayer 5.5"));
        assertTrue(commandsRun.contains("zn prank AdminPlayer 6"));
    }

    @Test
    void prankInventoryClassesAndDeadKeysAreRemovedWhileContainersRemain() throws Exception {
        assertThrows(ClassNotFoundException.class, () -> Class.forName("dev.zellys.nexus.dialog.PrankInventoryHolder"));
        assertThrows(ClassNotFoundException.class, () -> Class.forName("dev.zellys.nexus.dialog.PrankInventoryListener"));
        assertFalse(Arrays.stream(TranslationKey.values()).anyMatch(k -> k.name().startsWith("DIALOG_PRANK_INV_")));
        assertNotNull(Class.forName("dev.zellys.nexus.toolkit.commands.items.DisposalCommand"));
        assertNotNull(Class.forName("dev.zellys.nexus.toolkit.commands.items.EnderChestCommand"));
        assertNotNull(Class.forName("dev.zellys.nexus.inventory.InventoryModule"));
    }

    @Test
    void shippedPrankConfigAndPluginHaveNoInventoryFallback() throws Exception {
        assertFalse(Arrays.stream(ZellysNexus.class.getDeclaredFields())
                .anyMatch(f -> f.getName().toLowerCase().contains("prankinventory")));
        assertFalse(Arrays.stream(ZellysNexus.class.getDeclaredMethods())
                .anyMatch(m -> m.getName().toLowerCase().contains("prankinventory")));
        assertFalse(Arrays.stream(PrankDialog.class.getDeclaredMethods())
                .anyMatch(m -> m.getName().toLowerCase().contains("inventory") || m.getName().toLowerCase().contains("fallback")));

        assertNull(HomesAndPrankDialogTest.class.getClassLoader().getResourceAsStream("modules/prank/config.yml"),
                "Standalone modules/prank/config.yml must not ship");
        try (InputStream in = HomesAndPrankDialogTest.class.getClassLoader().getResourceAsStream("modules/toolkit/config.yml")) {
            assertNotNull(in, "modules/toolkit/config.yml must exist");
            String content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertFalse(content.contains("PrankInventory"));
            assertFalse(content.contains("inventory"));
            assertFalse(content.contains("fallback"));
        }
    }

    private Player fakePlayer(UUID uuid, Set<String> permissions) {
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> uuid;
                    case "hasPermission" -> permissions.contains(String.valueOf(args[0]));
                    case "getName" -> "AdminPlayer";
                    case "isOp" -> true;
                    case "getLocation" -> playerLocation;
                    case "getEffectivePermissions" -> Collections.emptySet();
                    case "performCommand" -> {
                        commandsRun.add(String.valueOf(args[0]));
                        yield true;
                    }
                    case "equals" -> proxy == args[0];
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static void resetBukkitServer() {
        try {
            Field serverField = Bukkit.class.getDeclaredField("server");
            serverField.setAccessible(true);
            serverField.set(null, null);
        } catch (Throwable ignored) {
        }
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0d;
        return null;
    }
}
