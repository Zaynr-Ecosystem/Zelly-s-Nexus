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

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.ban.BanDialog;
import dev.zellys.nexus.clans.ClanMenu;
import dev.zellys.nexus.clans.ClanService;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.homes.HomeRecord;
import dev.zellys.nexus.homes.HomesDialog;
import dev.zellys.nexus.homes.HomesService;
import dev.zellys.nexus.jail.JailDialog;
import dev.zellys.nexus.jail.JailService;
import dev.zellys.nexus.servercontrol.ServerControlDialog;
import dev.zellys.nexus.servercontrol.ServerControlService;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

final class DestructiveDialogDoubleClickTest {

    @TempDir
    Path tempDir;

    private CapturingBridge bridge;
    private ZellysNexus plugin;
    private Player player;
    private UUID playerId;
    private World world;
    private List<String> commandsRun;
    private List<String> messagesSent;
    private AtomicInteger shutdownCalls;

    @BeforeEach
    void setUp() throws Exception {
        resetBukkitServer();
        bridge = new CapturingBridge();
        DialogBridgeFactory.setTestBridge(bridge);
        commandsRun = new ArrayList<>();
        messagesSent = new ArrayList<>();
        shutdownCalls = new AtomicInteger();

        world = (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[]{World.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getName" -> "world";
                    case "getSpawnLocation" -> new Location(p instanceof World w ? w : null, 0, 64, 0);
                    default -> defaultValue(m.getReturnType());
                });

        PluginManager pluginManager = (PluginManager) Proxy.newProxyInstance(
                PluginManager.class.getClassLoader(),
                new Class<?>[]{PluginManager.class},
                (p, m, args) -> defaultValue(m.getReturnType()));

        Server server = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getOnlinePlayers" -> Collections.emptyList();
                    case "getWorlds" -> List.of(world);
                    case "getWorld" -> world;
                    case "getPluginManager" -> pluginManager;
                    case "getLogger" -> Logger.getLogger("DoubleClickTest");
                    case "getName" -> "TestServer";
                    case "getVersion" -> "1.0.0";
                    case "isGlobalTickThread" -> true;
                    case "isOwnedByCurrentRegion" -> true;
                    case "shutdown" -> {
                        shutdownCalls.incrementAndGet();
                        yield null;
                    }
                    default -> defaultValue(m.getReturnType());
                });

        Field serverStatic = Bukkit.class.getDeclaredField("server");
        serverStatic.setAccessible(true);
        serverStatic.set(null, server);

        Field f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        Unsafe unsafe = (Unsafe) f.get(null);
        plugin = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);

        setField(ZellysNexus.class, plugin, "translator", new Translator("en"));
        setField(JavaPlugin.class, plugin, "dataFolder", tempDir.toFile());
        setField(JavaPlugin.class, plugin, "logger", Logger.getLogger("DoubleClickTest"));
        setField(JavaPlugin.class, plugin, "server", server);
        setField(JavaPlugin.class, plugin, "description",
                new PluginDescriptionFile("ZellysNexus", "0.1.0", "dev.zellys.nexus.ZellysNexus"));

        playerId = UUID.randomUUID();
        player = fakePlayer(playerId, "AdminPlayer", Set.of("zn.admin"));
    }

    @AfterEach
    void tearDown() {
        DialogBridgeFactory.setTestBridge(null);
        PaperDialogs.setTestOpener(null);
        DialogActionGuard.clearAll();
        if (bridge != null) {
            bridge.clear();
        }
        resetBukkitServer();
    }

    @Test
    void deleteHomeDoubleClickExecutesOnlyOnce() {
        HomesService service = new HomesService(plugin);
        service.setHome(player, "base");
        HomeRecord home = service.getHome(playerId, "base");
        assertNotNull(home);

        HomesDialog.showDeleteConfirm(plugin, player, service, home, DialogOrigin.NONE);
        DialogButton confirm = bridge.findButton("confirm_del");
        assertNotNull(confirm);

        confirm.onClick().handle(player);
        confirm.onClick().handle(player);

        assertEquals(1, messagesSent.size());
    }

    @Test
    void inventoryClearAndRollbackDoubleClickExecuteOnlyOnce() {
        InventoryDialog.show(plugin, player, DialogOrigin.NONE);
        DialogButton clearBtn = bridge.findButton("clear");
        DialogButton rollbackBtn = bridge.findButton("rollback");
        assertNotNull(clearBtn);
        assertNotNull(rollbackBtn);

        clearBtn.onClick().handle(player);
        clearBtn.onClick().handle(player);
        assertEquals(List.of("zn inventory clear"), commandsRun);

        commandsRun.clear();
        rollbackBtn.onClick().handle(player);
        rollbackBtn.onClick().handle(player);
        assertEquals(List.of("zn inventory snapshots"), commandsRun);
    }

    @Test
    void serverStopRestartAndImmediateDoubleClickExecuteOnlyOnce() {
        ServerControlService service = new ServerControlService(plugin);

        ServerControlDialog.show(plugin, player, service, DialogOrigin.NONE);
        DialogButton stopBtn = bridge.findButton("stop");
        assertNotNull(stopBtn);
        stopBtn.onClick().handle(player);
        stopBtn.onClick().handle(player);
        assertEquals(0, messagesSent.size());

        service.cancelCountdown();
        messagesSent.clear();
        bridge.clear();

        ServerControlDialog.show(plugin, player, service, DialogOrigin.NONE);
        DialogButton restartBtn = bridge.findButton("restart");
        assertNotNull(restartBtn);
        restartBtn.onClick().handle(player);
        restartBtn.onClick().handle(player);
        assertEquals(0, messagesSent.size());

        service.cancelCountdown();
        bridge.clear();

        ServerControlDialog.show(plugin, player, service, DialogOrigin.NONE);
        DialogButton immediateBtn = bridge.findButton("immediate");
        assertNotNull(immediateBtn);
        immediateBtn.onClick().handle(player);
        assertEquals(0, shutdownCalls.get());
        DialogButton confirmImmediate = bridge.findButton("confirm_immediate");
        assertNotNull(confirmImmediate);
        confirmImmediate.onClick().handle(player);
        confirmImmediate.onClick().handle(player);
        assertEquals(1, shutdownCalls.get());
    }

    @Test
    void unbanDoubleSubmitExecutesOnlyOnce() {
        BanDialog.show(plugin, player, DialogOrigin.NONE);
        DialogButton unbanBtn = bridge.findButton("unban_player");
        assertNotNull(unbanBtn);

        bridge.clear();
        unbanBtn.onClick().handle(player);
        Consumer<String> submit = bridge.lastSubmit();
        assertNotNull(submit);

        submit.accept("Griefer");
        submit.accept("Griefer");
        assertEquals(List.of("zn toolkit unban Griefer"), commandsRun);
    }

    @Test
    void jailReleaseDoubleSubmitExecutesOnlyOnce() {
        JailService service = new JailService(plugin);
        service.addJail("cell1", new Location(world, 0, 64, 0));
        Player inmate = fakePlayer(UUID.randomUUID(), "Inmate", Set.of());
        service.jailPlayer(inmate, "cell1", 0L, "test");

        JailDialog.showUnjailPrompt(plugin, player, service, DialogOrigin.NONE);
        Consumer<String> submit = bridge.lastSubmit();
        assertNotNull(submit);

        submit.accept("Inmate");
        submit.accept("Inmate");
        assertEquals(1, messagesSent.size());
    }

    @Test
    void leaveClanAsksForConfirmationAndConfirmDoubleClickExecutesOnlyOnce() {
        ClanService service = new ClanService(new YamlStore(tempDir.resolve("clans.yml")));
        UUID owner = UUID.randomUUID();
        service.create(owner, "Alpha");
        service.invite(owner, playerId);
        service.accept(playerId);
        ClanMenu.show(plugin, service, player, null);
        DialogButton leaveBtn = bridge.findButton("leave");
        assertNotNull(leaveBtn);

        leaveBtn.onClick().handle(player);
        assertEquals(List.of(), commandsRun);

        DialogButton confirmBtn = bridge.findButton("confirm_leave");
        assertNotNull(confirmBtn);
        confirmBtn.onClick().handle(player);
        confirmBtn.onClick().handle(player);
        assertEquals(List.of("zn clans leave"), commandsRun);
    }

    @Test
    void theClanOwnerGetsDisbandInsteadOfLeave() {
        ClanService service = new ClanService(new YamlStore(tempDir.resolve("clans-owner.yml")));
        service.create(playerId, "Beta");
        ClanMenu.show(plugin, service, player, null);
        org.junit.jupiter.api.Assertions.assertNull(bridge.findButton("leave"));
        bridge.findButton("disband").onClick().handle(player);
        bridge.findButton("confirm_disband").onClick().handle(player);
        assertEquals(List.of("zn clans disband"), commandsRun);
    }

    @Test
    void actionGuardBlocksInFlightReentryAndReleasesInFinally() {
        AtomicInteger runs = new AtomicInteger();
        boolean first = DialogActionGuard.runExclusive(playerId, "test:action", () -> {
            runs.incrementAndGet();
            boolean nested = DialogActionGuard.runExclusive(playerId, "test:action", runs::incrementAndGet);
            org.junit.jupiter.api.Assertions.assertFalse(nested);
        });
        org.junit.jupiter.api.Assertions.assertTrue(first);
        assertEquals(1, runs.get());

        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () ->
                DialogActionGuard.runExclusive(playerId, "test:action", () -> {
                    throw new IllegalStateException("boom");
                }));

        boolean afterException = DialogActionGuard.runExclusive(playerId, "test:action", runs::incrementAndGet);
        org.junit.jupiter.api.Assertions.assertTrue(afterException);
        assertEquals(2, runs.get());
    }

    private static PaperDialogs.Button buttonLabelled(List<PaperDialogs.Button> buttons, String label) {
        return buttons.stream()
                .filter(b -> PlainTextComponentSerializer.plainText().serialize(b.label()).equals(label))
                .findFirst()
                .orElse(null);
    }

    private Player fakePlayer(UUID id, String name, Set<String> permissions) {
        Location loc = new Location(world, 10, 64, 10);
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getUniqueId" -> id;
                    case "getName" -> name;
                    case "isOnline" -> true;
                    case "getWorld" -> world;
                    case "getLocation" -> loc;
                    case "hasPermission" -> permissions.contains(String.valueOf(args[0])) || permissions.contains("zn.admin");
                    case "performCommand" -> {
                        commandsRun.add(String.valueOf(args[0]));
                        yield true;
                    }
                    case "sendMessage", "sendActionBar" -> {
                        if (args != null && args.length > 0 && args[0] != null) {
                            if (args[0] instanceof Component c) {
                                messagesSent.add(PlainTextComponentSerializer.plainText().serialize(c));
                            } else {
                                messagesSent.add(String.valueOf(args[0]));
                            }
                        }
                        yield null;
                    }
                    case "teleportAsync" -> java.util.concurrent.CompletableFuture.completedFuture(true);
                    case "showDialog", "closeDialog" -> null;
                    case "hashCode" -> id.hashCode();
                    case "equals" -> p == args[0];
                    default -> defaultValue(m.getReturnType());
                });
    }

    private static void setField(Class<?> owner, Object target, String name, Object value) throws Exception {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static void resetBukkitServer() {
        try {
            Field serverField = Bukkit.class.getDeclaredField("server");
            serverField.setAccessible(true);
            serverField.set(null, null);
        } catch (ReflectiveOperationException ignored) {
        }
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0;
        if (type == float.class) return 0.0f;
        return null;
    }

    private static final class CapturingBridge implements DialogBridge {
        private final List<DialogButton> buttons = new ArrayList<>();
        private Consumer<String> lastSubmit;

        void clear() {
            buttons.clear();
            lastSubmit = null;
        }

        DialogButton findButton(String id) {
            return buttons.stream().filter(b -> id.equals(b.id())).findFirst().orElse(null);
        }

        Consumer<String> lastSubmit() {
            return lastSubmit;
        }

        @Override
        public void closeDialog(@NotNull Player player) {
        }

        @Override
        public void showNotice(@NotNull Player player, @NotNull Component title, @NotNull List<Component> body, @Nullable DialogButton ok) {
            buttons.clear();
            if (ok != null) buttons.add(ok);
        }

        @Override
        public void showConfirmation(@NotNull Player player, @NotNull Component title, @NotNull List<Component> body, @NotNull DialogButton yes, @NotNull DialogButton no) {
            buttons.clear();
            buttons.add(yes);
            buttons.add(no);
        }

        @Override
        public void showMultiAction(@NotNull Player player, @NotNull Component title, @NotNull List<Component> body, @NotNull List<DialogButton> actions) {
            buttons.clear();
            buttons.addAll(actions);
        }

        @Override
        public void showMultiAction(@NotNull Player player, @NotNull Component title, @NotNull List<DialogBodyEntry> body, @NotNull List<DialogButton> actions, @Nullable DialogButton exit, int columns) {
            buttons.clear();
            buttons.addAll(actions);
            if (exit != null) buttons.add(exit);
        }

        @Override
        public void showValueInput(@NotNull Player player, @NotNull Component title, @NotNull List<DialogBodyEntry> body, @NotNull DialogTextField field, @NotNull Consumer<String> onSubmit, @Nullable DialogButton back) {
            buttons.clear();
            if (back != null) buttons.add(back);
            this.lastSubmit = onSubmit;
        }

        @Override
        public void showSearchDialog(@NotNull Player player, @NotNull Component title, @NotNull List<DialogBodyEntry> body, @NotNull DialogTextField field, @NotNull List<DialogButton> actions, @Nullable DialogButton exit, int columns, @NotNull Consumer<String> onSearch) {
            buttons.clear();
            buttons.addAll(actions);
            if (exit != null) buttons.add(exit);
            this.lastSubmit = onSearch;
        }
    }
}
