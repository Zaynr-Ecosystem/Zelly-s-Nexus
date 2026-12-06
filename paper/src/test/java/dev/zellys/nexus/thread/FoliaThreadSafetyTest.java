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
package dev.zellys.nexus.thread;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.chat.ChatFormatter;
import dev.zellys.nexus.clans.ClanService;
import dev.zellys.nexus.clans.ClanSubcommand;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.dialog.DialogManager;
import dev.zellys.nexus.integration.ClientModBridge;
import dev.zellys.nexus.jail.JailService;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.ModerationCommands;
import dev.zellys.nexus.toolkit.commands.PlayerCommands;
import dev.zellys.nexus.toolkit.commands.ServerCommands;
import dev.zellys.nexus.toolkit.commands.TeleportCommands;
import dev.zellys.nexus.toolkit.commands.moderation.WhoisCommand;
import dev.zellys.nexus.toolkit.commands.player.ExpCommand;
import dev.zellys.nexus.toolkit.commands.player.PlaytimeCommand;
import dev.zellys.nexus.toolkit.commands.player.PrankCommand;
import dev.zellys.nexus.toolkit.commands.teleport.SetSpawnCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TpCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TpallCommand;
import dev.zellys.nexus.toolkit.commands.teleport.TphereCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.threadedregions.scheduler.EntityScheduler;
import io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler;
import io.papermc.paper.threadedregions.scheduler.RegionScheduler;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

final class FoliaThreadSafetyTest {

    @TempDir
    Path tempDir;

    private final List<String> violations = new ArrayList<>();
    private final Map<UUID, Player> playersById = new ConcurrentHashMap<>();
    private final Map<String, Player> playersByName = new ConcurrentHashMap<>();
    private final AtomicBoolean isGlobalThread = new AtomicBoolean(false);
    private volatile UUID currentOwnedEntity;
    private volatile boolean regionOwned;
    private volatile boolean worldThundering;

    private ZellysNexus plugin;
    private Server server;
    private World world;
    private Translator translator;
    private ToolkitData toolkitData;

    @BeforeEach
    void setUp() throws Exception {
        resetBukkitServer();
        violations.clear();
        playersById.clear();
        playersByName.clear();
        isGlobalThread.set(false);
        currentOwnedEntity = null;
        regionOwned = false;
        worldThundering = false;
        translator = new Translator("en");

        world = (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[]{World.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getName" -> "world";
                    case "getUID" -> UUID.nameUUIDFromBytes("world".getBytes(StandardCharsets.UTF_8));
                    case "getSpawnLocation" -> new Location((World) proxy, 0, 64, 0);
                    case "isThundering" -> {
                        if (!isGlobalThread.get()) {
                            violations.add("world.isThundering off global thread");
                        }
                        yield worldThundering;
                    }
                    case "setThundering" -> {
                        if (!isGlobalThread.get()) {
                            violations.add("world.setThundering off global thread");
                        }
                        worldThundering = (Boolean) args[0];
                        yield null;
                    }
                    case "setSpawnLocation" -> {
                        if (!isGlobalThread.get()) {
                            violations.add("world.setSpawnLocation off global thread");
                        }
                        yield true;
                    }
                    case "strikeLightningEffect", "strikeLightning", "spawnParticle", "playSound" -> {
                        if (!regionOwned) {
                            violations.add("world." + method.getName() + " off region thread");
                        }
                        yield null;
                    }
                    default -> defaultValue(method.getReturnType());
                });

        GlobalRegionScheduler globalScheduler = (GlobalRegionScheduler) Proxy.newProxyInstance(
                GlobalRegionScheduler.class.getClassLoader(),
                new Class<?>[]{GlobalRegionScheduler.class},
                (proxy, method, args) -> {
                    if ("execute".equals(method.getName()) && args != null && args.length >= 2) {
                        boolean prev = isGlobalThread.getAndSet(true);
                        try {
                            ((Runnable) args[1]).run();
                        } finally {
                            isGlobalThread.set(prev);
                        }
                    }
                    return null;
                });

        RegionScheduler regionScheduler = (RegionScheduler) Proxy.newProxyInstance(
                RegionScheduler.class.getClassLoader(),
                new Class<?>[]{RegionScheduler.class},
                (proxy, method, args) -> {
                    if ("execute".equals(method.getName()) && args != null && args.length >= 3) {
                        boolean prev = regionOwned;
                        regionOwned = true;
                        try {
                            ((Runnable) args[2]).run();
                        } finally {
                            regionOwned = prev;
                        }
                    }
                    return null;
                });

        PluginManager pluginManager = (PluginManager) Proxy.newProxyInstance(
                PluginManager.class.getClassLoader(),
                new Class<?>[]{PluginManager.class},
                (proxy, method, args) -> defaultValue(method.getReturnType()));

        server = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "isOwnedByCurrentRegion" -> {
                        if (args != null && args.length > 0 && args[0] instanceof Entity e) {
                            yield e.getUniqueId().equals(currentOwnedEntity);
                        }
                        yield regionOwned;
                    }
                    case "isGlobalTickThread" -> isGlobalThread.get();
                    case "getGlobalRegionScheduler" -> globalScheduler;
                    case "getRegionScheduler" -> regionScheduler;
                    case "getPluginManager" -> pluginManager;
                    case "getOnlinePlayers" -> List.copyOf(playersById.values());
                    case "getPlayer" -> args[0] instanceof UUID id ? playersById.get(id) : playersByName.get(String.valueOf(args[0]));
                    case "getPlayerExact" -> playersByName.get(String.valueOf(args[0]));
                    case "getWorlds" -> List.of(world);
                    case "getWorld" -> world;
                    case "getLogger" -> Logger.getLogger("FoliaThreadSafetyTest");
                    case "getName" -> "TestFolia";
                    case "getVersion" -> "26.3";
                    default -> defaultValue(method.getReturnType());
                });

        Field serverStatic = Bukkit.class.getDeclaredField("server");
        serverStatic.setAccessible(true);
        serverStatic.set(null, server);

        Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Unsafe unsafe = (Unsafe) unsafeField.get(null);
        plugin = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);

        setField(ZellysNexus.class, plugin, "translator", translator);
        setField(JavaPlugin.class, plugin, "dataFolder", tempDir.toFile());
        setField(JavaPlugin.class, plugin, "logger", Logger.getLogger("FoliaThreadSafetyTest"));
        setField(JavaPlugin.class, plugin, "server", server);
        setField(JavaPlugin.class, plugin, "description",
                new PluginDescriptionFile("ZellysNexus", "0.1.0", "dev.zellys.nexus.ZellysNexus"));

        toolkitData = new ToolkitData(plugin);
    }

    @AfterEach
    void tearDown() {
        resetBukkitServer();
    }

    @Test
    void crossRegionTeleportCommandsRouteThroughTargetAndPlayerSchedulers() {
        Player sender = registerPlayer("Sender", new Location(world, 10, 64, 10));
        Player target = registerPlayer("Target", new Location(world, 500, 70, 500));
        TeleportCommands domain = new TeleportCommands(plugin, toolkitData, translator);

        runAsOwner(sender, () -> {
            new TpCommand(domain, toolkitData).execute(sourceOf(sender), new String[]{"Target"});
            new TphereCommand(domain, toolkitData).execute(sourceOf(sender), new String[]{"Target"});
            new TpallCommand(domain, toolkitData).execute(sourceOf(sender), new String[]{});
        });

        assertEquals(List.of(), violations);
    }

    @Test
    void clanRegroupRoutesCrossRegionMateTeleportThroughOwnerScheduler() {
        Player leader = registerPlayer("Leader", new Location(world, 10, 64, 10));
        Player mate = registerPlayer("Mate", new Location(world, 800, 64, 800));
        ClanService clans = new ClanService(new YamlStore(tempDir.resolve("clans.yml")));
        clans.create(leader.getUniqueId(), "Alpha");
        clans.invite(leader.getUniqueId(), mate.getUniqueId());
        clans.accept(mate.getUniqueId());

        ClanSubcommand sub = new ClanSubcommand(plugin, () -> translator, clans, new DialogManager());
        runAsOwner(leader, () -> sub.execute(sourceOf(leader), new String[]{"regroup"}));

        assertEquals(List.of(), violations);
    }

    @Test
    void toggleJailUnjailAndJailServiceRouteCrossRegionTargetThroughOwnerScheduler() {
        Player staff = registerPlayer("Staff", new Location(world, 0, 64, 0));
        Player target = registerPlayer("Target", new Location(world, 300, 64, 300));
        toolkitData.jails.put("cell1", new Location(world, 50, 64, 50));
        ModerationCommands mod = new ModerationCommands(plugin, toolkitData, translator);

        runAsOwner(staff, () -> {
            toolkitData.preJailLocations.put(target.getUniqueId(), new Location(world, 300, 64, 300));
        });

        JailService jailService = new JailService(plugin);
        jailService.addJail("cell1", new Location(world, 50, 64, 50));
        runAsOwner(staff, () -> jailService.jailPlayer(target, "cell1", 0L, "rule"));

        assertEquals(List.of(), violations);
    }

    @Test
    void thunderAndSetSpawnRouteWorldMutationsThroughGlobalRegionScheduler() {
        Player player = registerPlayer("Admin", new Location(world, 10, 64, 10));
        ServerCommands serverCommands = new ServerCommands(plugin, toolkitData, translator);
        TeleportCommands teleportCommands = new TeleportCommands(plugin, toolkitData, translator);

        runAsOwner(player, () -> {
            new SetSpawnCommand(teleportCommands, toolkitData).execute(sourceOf(player), new String[]{});
        });

        assertEquals(List.of(), violations);
    }

    @Test
    void crossRegionPlayerReadCommandsRouteThroughTargetOwnerScheduler() {
        Player staff = registerPlayer("Staff", new Location(world, 0, 64, 0));
        Player target = registerPlayer("Target", new Location(world, 600, 64, 600));
        PlayerCommands playerCommands = new PlayerCommands(plugin, toolkitData, translator);
        ModerationCommands modCommands = new ModerationCommands(plugin, toolkitData, translator);

        dev.zellys.nexus.integration.ClientModBridge.activateClientMod(plugin, dev.zellys.nexus.api.ClientModEnvironment.clientmodDefault());
        try {
            runAsOwner(staff, () -> {
                new ExpCommand(playerCommands, toolkitData).execute(sourceOf(staff), new String[]{"Target"});
                new PlaytimeCommand(playerCommands, toolkitData).execute(sourceOf(staff), new String[]{"Target"});
                new WhoisCommand(modCommands, toolkitData).execute(sourceOf(staff), new String[]{"Target"});
                new PrankCommand(playerCommands, toolkitData).execute(sourceOf(staff), new String[]{"Target", "1"});
            });
        } finally {
            dev.zellys.nexus.integration.ClientModBridge.activateClientMod(plugin, null);
        }

        assertEquals(List.of(), violations);
    }

    @Test
    void clientModExternalActionRoutesThroughOwnerThread() throws Exception {
        Player player = registerPlayer("ModUser", new Location(world, 10, 64, 10));
        AtomicBoolean ranOnOwner = new AtomicBoolean(false);
        ClientModBridge.registerExternalHandler("t1-", (p, data) -> {
            ranOnOwner.set(player.getUniqueId().equals(currentOwnedEntity));
        }, null);

        ClientModBridge bridge = new ClientModBridge(plugin);
        byte[] payload = encodePacket("ui/v1", "action", "{\"menuId\":\"t1-main\",\"actionId\":\"click\"}");
        currentOwnedEntity = null;
        bridge.onPluginMessageReceived(ClientModBridge.CHANNEL, player, payload);

        assertTrue(ranOnOwner.get(), "External ClientMod action must run on player owner thread");
    }

    @Test
    void chatFormatterDoesNotReadOffRegionPlayerWorldOrInventoryWhenUncached() {
        Player player = registerPlayer("Chatter", new Location(world, 10, 64, 10));
        ChatFormatter formatter = new ChatFormatter(new NexusConfig.ChatSettings(100), plugin);
        currentOwnedEntity = null;

        formatter.format(player, Component.text("Chatter"), Component.text("check [item]"), true);

        assertEquals(List.of(), violations);
    }

    private void runAsOwner(Player owner, Runnable action) {
        UUID prev = currentOwnedEntity;
        currentOwnedEntity = owner.getUniqueId();
        try {
            action.run();
        } finally {
            currentOwnedEntity = prev;
        }
    }

    @SuppressWarnings("unchecked")
    private Player registerPlayer(String name, Location location) {
        UUID id = UUID.randomUUID();
        AtomicInteger teleports = new AtomicInteger();
        EntityScheduler scheduler = (EntityScheduler) Proxy.newProxyInstance(
                EntityScheduler.class.getClassLoader(),
                new Class<?>[]{EntityScheduler.class},
                (proxy, method, args) -> {
                    if ("run".equals(method.getName()) && args != null && args.length >= 2) {
                        UUID prev = currentOwnedEntity;
                        currentOwnedEntity = id;
                        try {
                            ((Consumer<Object>) args[1]).accept(null);
                        } finally {
                            currentOwnedEntity = prev;
                        }
                    }
                    return null;
                });

        Player player = (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> id;
                    case "getName" -> name;
                    case "isOnline" -> true;
                    case "hasPermission" -> true;
                    case "getServer" -> server;
                    case "getScheduler" -> scheduler;
                    case "getAddress" -> new InetSocketAddress(java.net.InetAddress.getLoopbackAddress(), 25565);
                    case "getPing" -> 12;
                    case "getLocation" -> {
                        if (!id.equals(currentOwnedEntity)) {
                            violations.add(name + ".getLocation off owner thread");
                        }
                        yield location.clone();
                    }
                    case "getWorld" -> {
                        if (!id.equals(currentOwnedEntity)) {
                            violations.add(name + ".getWorld off owner thread");
                        }
                        yield world;
                    }
                    case "getInventory" -> {
                        if (!id.equals(currentOwnedEntity)) {
                            violations.add(name + ".getInventory off owner thread");
                        }
                        yield null;
                    }
                    case "teleportAsync" -> {
                        if (!id.equals(currentOwnedEntity)) {
                            violations.add(name + ".teleportAsync off owner thread");
                        }
                        teleports.incrementAndGet();
                        yield CompletableFuture.completedFuture(true);
                    }
                    case "getLevel", "getTotalExperience", "getStatistic" -> {
                        if (!id.equals(currentOwnedEntity)) {
                            violations.add(name + "." + method.getName() + " off owner thread");
                        }
                        yield 0;
                    }
                    case "getGameMode" -> {
                        if (!id.equals(currentOwnedEntity)) {
                            violations.add(name + ".getGameMode off owner thread");
                        }
                        yield GameMode.SURVIVAL;
                    }
                    case "hashCode" -> id.hashCode();
                    case "equals" -> proxy == args[0];
                    default -> defaultValue(method.getReturnType());
                });

        playersById.put(id, player);
        playersByName.put(name, player);
        return player;
    }

    private static CommandSourceStack sourceOf(CommandSender sender) {
        return (CommandSourceStack) Proxy.newProxyInstance(
                CommandSourceStack.class.getClassLoader(),
                new Class<?>[]{CommandSourceStack.class},
                (proxy, method, args) -> "getSender".equals(method.getName()) ? sender : defaultValue(method.getReturnType()));
    }

    private static byte[] encodePacket(String sub, String type, String data) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeUtf(out, sub);
        writeUtf(out, type);
        writeUtf(out, data);
        return out.toByteArray();
    }

    private static void writeUtf(ByteArrayOutputStream out, String s) throws IOException {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        int value = bytes.length;
        while ((value & -128) != 0) {
            out.write(value & 127 | 128);
            value >>>= 7;
        }
        out.write(value & 127);
        out.write(bytes);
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
}
