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
package dev.zellys.nexus.command;

import dev.zellys.nexus.api.ClientModEnvironment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.auth.AuthModule;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.PrankDialog;
import dev.zellys.nexus.dialog.RecordingDialogBridge;
import dev.zellys.nexus.dialog.ToolkitDialog;
import dev.zellys.nexus.dialog.UserMenuDialog;
import dev.zellys.nexus.integration.ClientModBridge;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.PlayerCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.threadedregions.scheduler.EntityScheduler;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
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
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

final class ClientModActivationTest {

    private static final Gson GSON = new Gson();

    @AfterEach
    void tearDown() throws Exception {
        DialogBridgeFactory.setTestBridge(null);
        resetStaticBridgeAndServer();
    }

    @Test
    void shippedConfigHasNoClientModSwitchAndStartsAsConsumer() throws Exception {
        YamlConfiguration shipped = new YamlConfiguration();
        try (var stream = ClientModActivationTest.class.getResourceAsStream("/config.yml")) {
            assertNotNull(stream);
            shipped.loadFromString(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        }

        assertFalse(shipped.contains("clientmod.enabled", true));
        NexusConfig defaults = NexusConfig.load(shipped);
        assertFalse(defaults.clientmodEnabled());
        assertEquals("consumer", defaults.clientmod().profile());

        YamlConfiguration staleKey = new YamlConfiguration();
        staleKey.set("clientmod.enabled", true);
        assertFalse(NexusConfig.load(staleKey).clientmodEnabled());
    }

    @Test
    void clientmodCommandOnlyReportsStatusAndApiActivationTurnsClientModOn(@TempDir Path tempDir) throws Exception {
        TestHarness harness = createHarness(tempDir, "en", false, List.of());
        ZnRootCommand root = new ZnRootCommand(harness.plugin, harness.translator);
        ClientModCommand clientmodCommand = new ClientModCommand(harness.plugin);
        root.registerHandler("clientmod", null, ClientModCommand.PERMISSION, TranslationKey.CMD_CLIENTMOD_DESCRIPTION, clientmodCommand);

        assertEquals("zn.clientmod.admin", ClientModCommand.PERMISSION);
        assertTrue(clientmodCommand.allowConsole());
        assertNull(root.modules().get("clientmod").alias());

        List<Component> deniedMessages = new ArrayList<>();
        Player nobody = playerStub(UUID.randomUUID(), "Nobody", Set.of(), deniedMessages, new ArrayList<>(), immediateScheduler());
        CommandSourceStack nobodySource = sourceOf(nobody);
        assertFalse(root.suggest(nobodySource, new String[] {""}).contains("clientmod"));
        root.execute(nobodySource, new String[] {"clientmod", "status"});
        assertEquals(plain(Messages.of(harness.translator, TranslationKey.CMD_NO_PERMISSION)), plain(deniedMessages.getFirst()));

        List<Component> opMessages = new ArrayList<>();
        Player clientmodAdmin = playerStub(UUID.randomUUID(), "Operator", Set.of(ClientModCommand.PERMISSION), opMessages, new ArrayList<>(), immediateScheduler());
        CommandSourceStack opSource = sourceOf(clientmodAdmin);
        assertEquals(List.of("status"), List.copyOf(root.suggest(opSource, new String[] {"clientmod", ""})));
        assertTrue(root.suggest(opSource, new String[] {"clientmod", "en"}).isEmpty());

        root.execute(opSource, new String[] {"clientmod", "enable"});
        assertEquals(plain(Messages.of(harness.translator, TranslationKey.CLIENTMOD_USAGE)), plain(opMessages.getLast()));
        assertFalse(harness.plugin.isClientModActive());

        root.execute(opSource, new String[] {"clientmod", "status"});
        assertTrue(plain(opMessages.getLast()).contains("consumer"), plain(opMessages.getLast()));

        ClientModBridge.activateClientMod(harness.plugin, ClientModEnvironment.clientmodDefault());
        assertTrue(harness.plugin.isClientModActive());
        root.execute(opSource, new String[] {"clientmod", "status"});
        assertTrue(plain(opMessages.getLast()).contains("clientmod"), plain(opMessages.getLast()));

        setField(harness.plugin, ZellysNexus.class, "translator", new Translator("es"));
        root.updateTranslator(harness.plugin.translator());
        root.execute(opSource, new String[] {"clientmod"});
        assertEquals(plain(Messages.of(harness.plugin.translator(), TranslationKey.CLIENTMOD_USAGE)), plain(opMessages.getLast()));
    }

    @Test
    void broadcastsProfileViaOwnerThreadHandlesLateJoinAndIgnoresClientsWithoutMod(@TempDir Path tempDir) throws Exception {
        List<Runnable> modOwnerTasks = new ArrayList<>();
        AtomicInteger vanillaScheduled = new AtomicInteger();
        List<byte[]> modOutgoing = new ArrayList<>();
        List<byte[]> vanillaOutgoing = new ArrayList<>();
        List<byte[]> lateJoinOutgoing = new ArrayList<>();

        Player modPlayer = playerStub(UUID.randomUUID(), "ModClient", Set.of(), new ArrayList<>(), modOutgoing, queueingScheduler(modOwnerTasks));
        Player vanillaPlayer = playerStub(UUID.randomUUID(), "VanillaClient", Set.of(), new ArrayList<>(), vanillaOutgoing, countingScheduler(vanillaScheduled));
        Player lateModPlayer = playerStub(UUID.randomUUID(), "LateModClient", Set.of(), new ArrayList<>(), lateJoinOutgoing, immediateScheduler());

        TestHarness harness = createHarness(tempDir, "en", false, List.of(modPlayer, vanillaPlayer));
        harness.bridge.onPluginMessageReceived(ClientModBridge.CHANNEL, modPlayer, encodePacket("hello", "{\"protocol\":\"ui/v1\",\"mode\":\"custom\",\"features\":[\"ui_menus\",\"hub\"]}"));
        assertEquals("consumer", lastPacketJson(modOutgoing, "welcome").get("profile").getAsString());
        modOutgoing.clear();

        ClientModBridge.activateClientMod(harness.plugin, ClientModEnvironment.clientmodDefault());
        assertEquals(1, modOwnerTasks.size(), "profile_update must be queued through ThreadRouter.owner");
        assertEquals(0, vanillaScheduled.get(), "Client without mod must not be queued");
        assertTrue(modOutgoing.isEmpty(), "profile_update must wait for player owner thread");
        assertTrue(vanillaOutgoing.isEmpty(), "Client without mod must receive no packets");

        modOwnerTasks.removeFirst().run();
        assertEquals("clientmod", lastPacketJson(modOutgoing, "profile_update").get("profile").getAsString());
        assertTrue(vanillaOutgoing.isEmpty());

        harness.bridge.onPluginMessageReceived(ClientModBridge.CHANNEL, lateModPlayer, encodePacket("hello", "{\"protocol\":\"ui/v1\",\"mode\":\"custom\"}"));
        assertEquals("clientmod", lastPacketJson(lateJoinOutgoing, "welcome").get("profile").getAsString());

        modOutgoing.clear();
        modOwnerTasks.clear();
        ClientModBridge.activateClientMod(harness.plugin, ClientModEnvironment.consumerDefault());
        assertEquals(1, modOwnerTasks.size());
        assertEquals(0, vanillaScheduled.get());
        modOwnerTasks.removeFirst().run();
        assertEquals("consumer", lastPacketJson(modOutgoing, "profile_update").get("profile").getAsString());
        assertTrue(vanillaOutgoing.isEmpty());

        lateJoinOutgoing.clear();
        harness.bridge.onPluginMessageReceived(ClientModBridge.CHANNEL, lateModPlayer, encodePacket("hello", "{\"protocol\":\"ui/v1\",\"mode\":\"custom\"}"));
        assertEquals("consumer", lastPacketJson(lateJoinOutgoing, "welcome").get("profile").getAsString());
    }

    @Test
    void apiActivationIsNotWrittenToConfigAndEndsWithTheServer(@TempDir Path tempDir) throws Exception {
        TestHarness firstBoot = createHarness(tempDir, "en", false, List.of());
        ClientModBridge.activateClientMod(firstBoot.plugin, ClientModEnvironment.clientmodDefault());
        assertTrue(firstBoot.plugin.isClientModActive());

        YamlConfiguration saved = YamlConfiguration.loadConfiguration(tempDir.resolve("config.yml").toFile());
        assertFalse(saved.contains("clientmod.enabled", true));

        resetStaticBridgeAndServer();

        List<byte[]> outgoing = new ArrayList<>();
        Player rejoining = playerStub(UUID.randomUUID(), "RejoinMod", Set.of(), new ArrayList<>(), outgoing, immediateScheduler());
        TestHarness secondBoot = createHarnessFromDisk(tempDir, "en", List.of(rejoining));
        assertFalse(secondBoot.plugin.isClientModActive());
        secondBoot.bridge.onPluginMessageReceived(ClientModBridge.CHANNEL, rejoining, encodePacket("hello", "{\"protocol\":\"ui/v1\",\"mode\":\"custom\"}"));
        assertEquals("consumer", lastPacketJson(outgoing, "welcome").get("profile").getAsString());
    }

    @Test
    void gatesPranksWhenClientModDisabledAndEnablesWhenActive(@TempDir Path tempDir) throws Exception {
        RecordingDialogBridge dialogBridge = new RecordingDialogBridge();
        DialogBridgeFactory.setTestBridge(dialogBridge);

        List<Component> senderMsgs = new ArrayList<>();
        List<Component> targetMsgs = new ArrayList<>();
        Player sender = playerStub(UUID.randomUUID(), "Staff", Set.of("zn.admin", "zn.toolkit.prank", "zn.player.prank"), senderMsgs, new ArrayList<>(), immediateScheduler());
        Player target = playerStub(UUID.randomUUID(), "Target", Set.of(), targetMsgs, new ArrayList<>(), immediateScheduler());

        TestHarness harness = createHarness(tempDir, "en", false, List.of(sender, target));
        Path toolkitDir = Files.createDirectories(dev.zellys.nexus.config.ModuleLayout.moduleDir(tempDir, "toolkit"));
        Files.writeString(toolkitDir.resolve("config.yml"), "enabled: true\n");
        YamlConfiguration rootYaml = YamlConfiguration.loadConfiguration(tempDir.resolve("config.yml").toFile());
        setField(harness.plugin, ZellysNexus.class, "config", NexusConfig.load(tempDir.toFile(), rootYaml));

        ToolkitData data = new ToolkitData(harness.plugin);
        PlayerCommands playerCommands = new PlayerCommands(harness.plugin, data, harness.translator);
        CommandSourceStack senderSource = sourceOf(sender);

        dev.zellys.nexus.text.Unthrottled.apply();
        playerCommands.execute(senderSource, new String[] {"prank", "Target", "1"});
        assertTrue(targetMsgs.isEmpty(), "Prank must not deliver when Client mod is disabled");
        assertEquals(plain(Messages.of(harness.translator, TranslationKey.CLIENTMOD_FEATURE_DISABLED)), plain(senderMsgs.getLast()));
        assertTrue(playerCommands.prankHandler().suggest(senderSource, new String[] {"Target", "1"}).isEmpty());

        senderMsgs.clear();
        PrankDialog.show(harness.plugin, sender, DialogOrigin.ROOT_MENU);
        assertNull(dialogBridge.lastInvocation(), "PrankDialog must not open when Client mod is disabled");
        assertEquals(plain(Messages.of(harness.translator, TranslationKey.CLIENTMOD_FEATURE_DISABLED)), plain(senderMsgs.getLast()));

        dialogBridge.clear();
        UserMenuDialog.show(harness.plugin, sender, DialogOrigin.NONE);
        assertFalse(dialogBridge.lastInvocation().actions().stream().map(DialogButton::id).toList().contains("prank"));

        dialogBridge.clear();
        ToolkitDialog.show(harness.plugin, sender, DialogOrigin.ROOT_MENU);
        assertFalse(dialogBridge.lastInvocation().actions().stream().map(DialogButton::id).toList().contains("prank"));

        ClientModBridge.activateClientMod(harness.plugin, ClientModEnvironment.clientmodDefault());
        senderMsgs.clear();
        targetMsgs.clear();

        playerCommands.execute(senderSource, new String[] {"prank", "Target", "1"});
        assertEquals(plain(Messages.of(harness.translator, TranslationKey.TOOLKIT_PRANK_LEVEL1)), plain(targetMsgs.getLast()));
        assertEquals(plain(Messages.of(harness.translator, TranslationKey.TOOLKIT_PRANK_EXECUTED, "Target", "1")), plain(senderMsgs.getLast()));
        assertEquals(List.of("1"), List.copyOf(playerCommands.prankHandler().suggest(senderSource, new String[] {"Target", "1"})));

        dialogBridge.clear();
        PrankDialog.show(harness.plugin, sender, DialogOrigin.ROOT_MENU);
        assertNotNull(dialogBridge.lastInvocation());
        assertEquals(8, dialogBridge.lastInvocation().actions().size());
        assertEquals("prank_worlds", dialogBridge.lastInvocation().actions().get(7).id());

        dialogBridge.clear();
        UserMenuDialog.show(harness.plugin, sender, DialogOrigin.NONE);
        assertTrue(dialogBridge.lastInvocation().actions().stream().map(DialogButton::id).toList().contains("prank"));

        dialogBridge.clear();
        ToolkitDialog.show(harness.plugin, sender, DialogOrigin.ROOT_MENU);
        assertTrue(dialogBridge.lastInvocation().actions().stream().map(DialogButton::id).toList().contains("prank"));
    }

    private record TestHarness(ZellysNexus plugin, ClientModBridge bridge, Translator translator) {
    }

    private static TestHarness createHarness(Path tempDir, String language, boolean clientmodEnabled, List<Player> online) throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("language", language);
        yaml.set("clientmod.profile", clientmodEnabled ? "clientmod" : "consumer");
        yaml.save(tempDir.resolve("config.yml").toFile());
        return createHarnessFromDisk(tempDir, language, online);
    }

    private static TestHarness createHarnessFromDisk(Path tempDir, String language, List<Player> online) throws Exception {
        Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Unsafe unsafe = (Unsafe) unsafeField.get(null);
        ZellysNexus nexus = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(tempDir.resolve("config.yml").toFile());
        NexusConfig config = NexusConfig.load(tempDir.toFile(), yaml);
        Translator translator = new Translator(language);

        PluginManager pm = (PluginManager) Proxy.newProxyInstance(
                PluginManager.class.getClassLoader(),
                new Class<?>[] {PluginManager.class},
                (p, m, args) -> defaultValue(m.getReturnType()));
        Server server = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[] {Server.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getOnlinePlayers" -> online;
                    case "getPlayerExact" -> online.stream().filter(pl -> args != null && args.length > 0 && pl.getName().equalsIgnoreCase(String.valueOf(args[0]))).findFirst().orElse(null);
                    case "getPlayer" -> online.stream().filter(pl -> args != null && args.length > 0 && pl.getName().equalsIgnoreCase(String.valueOf(args[0]))).findFirst().orElse(null);
                    case "getPluginManager" -> pm;
                    case "getLogger" -> Logger.getLogger("ClientModActivationTest");
                    case "isOwnedByCurrentRegion" -> false;
                    default -> defaultValue(m.getReturnType());
                });

        setField(nexus, JavaPlugin.class, "dataFolder", tempDir.toFile());
        setField(nexus, JavaPlugin.class, "logger", Logger.getLogger("ClientModActivationTest"));
        setField(nexus, JavaPlugin.class, "server", server);
        setField(nexus, ZellysNexus.class, "translator", translator);
        setField(nexus, ZellysNexus.class, "config", config);

        Field bukkitServer = Bukkit.class.getDeclaredField("server");
        bukkitServer.setAccessible(true);
        bukkitServer.set(null, server);

        Field authService = AuthModule.class.getDeclaredField("serviceInstance");
        authService.setAccessible(true);
        authService.set(null, null);

        ClientModBridge bridge = new ClientModBridge(nexus);
        Field instanceField = ClientModBridge.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        instanceField.set(null, bridge);

        Field overrideField = ClientModBridge.class.getDeclaredField("apiOverride");
        overrideField.setAccessible(true);
        overrideField.set(null, null);

        return new TestHarness(nexus, bridge, translator);
    }

    private static void resetStaticBridgeAndServer() throws Exception {
        Field instanceField = ClientModBridge.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        instanceField.set(null, null);

        Field overrideField = ClientModBridge.class.getDeclaredField("apiOverride");
        overrideField.setAccessible(true);
        overrideField.set(null, null);

        Field authService = AuthModule.class.getDeclaredField("serviceInstance");
        authService.setAccessible(true);
        authService.set(null, null);

        Field bukkitServer = Bukkit.class.getDeclaredField("server");
        bukkitServer.setAccessible(true);
        bukkitServer.set(null, null);
    }

    private static void setField(Object target, Class<?> owner, String name, Object value) throws Exception {
        Field f = owner.getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    @SuppressWarnings("unchecked")
    private static EntityScheduler immediateScheduler() {
        return (EntityScheduler) Proxy.newProxyInstance(
                EntityScheduler.class.getClassLoader(),
                new Class<?>[] {EntityScheduler.class},
                (p, m, args) -> {
                    if ("run".equals(m.getName()) && args != null && args.length >= 2 && args[1] instanceof Consumer<?> c) {
                        ((Consumer<Object>) c).accept(null);
                    }
                    return null;
                });
    }

    @SuppressWarnings("unchecked")
    private static EntityScheduler queueingScheduler(List<Runnable> queue) {
        return (EntityScheduler) Proxy.newProxyInstance(
                EntityScheduler.class.getClassLoader(),
                new Class<?>[] {EntityScheduler.class},
                (p, m, args) -> {
                    if ("run".equals(m.getName()) && args != null && args.length >= 2 && args[1] instanceof Consumer<?> c) {
                        queue.add(() -> ((Consumer<Object>) c).accept(null));
                    }
                    return null;
                });
    }

    private static EntityScheduler countingScheduler(AtomicInteger count) {
        return (EntityScheduler) Proxy.newProxyInstance(
                EntityScheduler.class.getClassLoader(),
                new Class<?>[] {EntityScheduler.class},
                (p, m, args) -> {
                    if ("run".equals(m.getName())) {
                        count.incrementAndGet();
                    }
                    return null;
                });
    }

    private static Player playerStub(
            UUID id,
            String name,
            Set<String> perms,
            List<Component> messages,
            List<byte[]> outgoing,
            EntityScheduler scheduler) {
        World world = (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[] {World.class},
                (p, m, args) -> "getName".equals(m.getName()) ? "world" : defaultValue(m.getReturnType()));
        Location loc = new Location(world, 0.0, 64.0, 0.0);
        InetSocketAddress addr = new InetSocketAddress("127.0.0.1", 25565);
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[] {Player.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getUniqueId" -> id;
                    case "getName" -> name;
                    case "isOnline" -> true;
                    case "getWorld" -> world;
                    case "getLocation" -> loc;
                    case "getAddress" -> addr;
                    case "getScheduler" -> scheduler;
                    case "hasPermission" -> args != null && args.length > 0 && perms.contains(String.valueOf(args[0]));
                    case "sendMessage", "sendActionBar" -> {
                        if (args != null && args.length > 0 && args[0] instanceof Component c) {
                            messages.add(c);
                        }
                        yield null;
                    }
                    case "getListeningPluginChannels" -> java.util.Set.of(dev.zellys.nexus.integration.ClientModBridge.CHANNEL);
                    case "sendPluginMessage" -> {
                        if (args != null && args.length >= 3 && args[2] instanceof byte[] bytes) {
                            outgoing.add(bytes);
                        }
                        yield null;
                    }
                    case "equals" -> p == args[0];
                    case "hashCode" -> id.hashCode();
                    default -> defaultValue(m.getReturnType());
                });
    }

    private static CommandSourceStack sourceOf(CommandSender sender) {
        return (CommandSourceStack) Proxy.newProxyInstance(
                CommandSourceStack.class.getClassLoader(),
                new Class<?>[] {CommandSourceStack.class},
                (p, m, args) -> "getSender".equals(m.getName()) ? sender : defaultValue(m.getReturnType()));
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
                match = GSON.fromJson(data, JsonObject.class);
            }
        }
        assertNotNull(match, "Expected packet of type " + expectedType);
        return match;
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0d;
        return null;
    }
}
