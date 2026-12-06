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
package dev.zellys.nexus.toolkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.toolkit.commands.TeleportCommands;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.threadedregions.scheduler.EntityScheduler;
import io.papermc.paper.threadedregions.scheduler.RegionScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

public final class TeleportCommandsTest {

    private Translator translator;
    private ToolkitData data;
    private TeleportCommands teleportCommands;
    private UUID playerUuid;

    @BeforeEach
    void setUp() {
        translator = new Translator("en");
        data = createTestData();
        teleportCommands = new TeleportCommands(null, data, translator);
        playerUuid = UUID.randomUUID();
    }

    @Test
    void testHomeAutocompletionReturnsExistingHomes() {
        Map<String, Object> homes = new ConcurrentHashMap<>();
        World mockWorld = createMockWorld("world");
        homes.put("base", new Location(mockWorld, 10, 64, 10));
        homes.put("farm", new Location(mockWorld, 20, 64, 20));
        homes.put("nether", new Location(mockWorld, 30, 64, 30));
        data.homesData.put(playerUuid.toString(), homes);

        Player player = createPlayer(playerUuid, "TestPlayer", Set.of("zn.teleport.home"), new ArrayList<>());
        CommandSourceStack source = createSource(player);

        Collection<String> allHomeSuggestions = teleportCommands.homeHandler().suggest(source, new String[] {""});
        assertEquals(List.of("base", "farm", "nether"), new ArrayList<>(allHomeSuggestions));

        Collection<String> filteredHomeSuggestions = teleportCommands.homeHandler().suggest(source, new String[] {"fa"});
        assertEquals(List.of("farm"), new ArrayList<>(filteredHomeSuggestions));

        Collection<String> delHomeSuggestions = teleportCommands.delhomeHandler().suggest(source, new String[] {"n"});
        assertEquals(List.of("nether"), new ArrayList<>(delHomeSuggestions));

        Collection<String> nonMatchingSuggestions = teleportCommands.homeHandler().suggest(source, new String[] {"xyz"});
        assertTrue(nonMatchingSuggestions.isEmpty());

        Collection<String> routerHomeSuggestions = teleportCommands.suggest(source, new String[] {"home", "b"});
        assertEquals(List.of("base"), new ArrayList<>(routerHomeSuggestions));
    }

    @Test
    void testPermissionCheckingPermitsAuthorizedAndRejectsUnauthorized() {
        List<Component> deniedMessages = new ArrayList<>();
        Player unauthorizedPlayer = createPlayer(playerUuid, "TestPlayer", Set.of("zn.other"), deniedMessages);
        CommandSourceStack unauthorizedSource = createSource(unauthorizedPlayer);

        dev.zellys.nexus.text.Unthrottled.apply();
        teleportCommands.spawnHandler().execute(unauthorizedSource, new String[] {});
        assertEquals(1, deniedMessages.size());
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION)),
                PlainTextComponentSerializer.plainText().serialize(deniedMessages.getFirst())
        );

        deniedMessages.clear();
        teleportCommands.execute(unauthorizedSource, new String[] {"spawn"});
        assertEquals(1, deniedMessages.size());
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION)),
                PlainTextComponentSerializer.plainText().serialize(deniedMessages.getFirst())
        );

        List<Component> authorizedMessages = new ArrayList<>();
        Player authorizedPlayer = createPlayer(playerUuid, "TestPlayer", Set.of("zn.teleport.spawn"), authorizedMessages);
        CommandSourceStack authorizedSource = createSource(authorizedPlayer);

        World mockWorld = createMockWorld("world");
        data.spawnData.put("spawn", new Location(mockWorld, 0, 64, 0));

        teleportCommands.spawnHandler().execute(authorizedSource, new String[] {});
        assertEquals(1, authorizedMessages.size());
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.TOOLKIT_SPAWN_TELEPORT)),
                PlainTextComponentSerializer.plainText().serialize(authorizedMessages.getFirst())
        );

        assertTrue(teleportCommands.hasPermission(authorizedPlayer, "spawn"));
        assertFalse(teleportCommands.hasPermission(unauthorizedPlayer, "spawn"));

        Player adminPlayer = createPlayer(UUID.randomUUID(), "AdminPlayer", Set.of("zn.admin"), new ArrayList<>());
        assertTrue(teleportCommands.hasPermission(adminPlayer, "setspawn"));

        Player legacyAdminPlayer = createPlayer(UUID.randomUUID(), "LegacyAdmin", Set.of("zn.toolkit.admin"), new ArrayList<>());
        assertTrue(teleportCommands.hasPermission(legacyAdminPlayer, "setspawn"));
        assertTrue(teleportCommands.hasPermission(legacyAdminPlayer, "tphere"));

        Player legacyNodePlayer = createPlayer(UUID.randomUUID(), "LegacyPlayer", Set.of("zn.toolkit.home"), new ArrayList<>());
        assertTrue(teleportCommands.hasPermission(legacyNodePlayer, "home"));
        assertFalse(teleportCommands.hasPermission(legacyNodePlayer, "warp"));
    }

    @Test
    void testConsoleSenderRejectedOnPlayerOnlyCommands() {
        List<Component> consoleMessages = new ArrayList<>();
        CommandSender consoleSender = createConsole(Set.of("zn.admin"), consoleMessages);
        CommandSourceStack consoleSource = createSource(consoleSender);

        teleportCommands.execute(consoleSource, new String[] {"spawn"});
        assertEquals(1, consoleMessages.size());
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY)),
                PlainTextComponentSerializer.plainText().serialize(consoleMessages.getFirst())
        );

        consoleMessages.clear();
        teleportCommands.homeHandler().execute(consoleSource, new String[] {});
        assertEquals(1, consoleMessages.size());
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.CMD_PLAYER_ONLY)),
                PlainTextComponentSerializer.plainText().serialize(consoleMessages.getFirst())
        );

        consoleMessages.clear();
        teleportCommands.settprHandler().execute(consoleSource, new String[] {"-500", "500"});
        assertEquals(1, consoleMessages.size());
        assertEquals(new ToolkitData.TprRange(-500, 500), data.tprRange());
    }

    @Test
    void testHandlerBridgesAndSubcommandRouting() {
        assertNotNull(teleportCommands.spawnHandler());
        assertNotNull(teleportCommands.setspawnHandler());
        assertNotNull(teleportCommands.homeHandler());
        assertNotNull(teleportCommands.sethomeHandler());
        assertNotNull(teleportCommands.delhomeHandler());
        assertNotNull(teleportCommands.homesHandler());
        assertNotNull(teleportCommands.tpaHandler());
        assertNotNull(teleportCommands.tpahereHandler());
        assertNotNull(teleportCommands.tpacceptHandler());
        assertNotNull(teleportCommands.tpdenyHandler());
        assertNotNull(teleportCommands.tpacancelHandler());
        assertNotNull(teleportCommands.rtpHandler());
        assertNotNull(teleportCommands.settprHandler());
        assertNotNull(teleportCommands.backHandler());
        assertNotNull(teleportCommands.topHandler());
        assertNotNull(teleportCommands.bottomHandler());
        assertNotNull(teleportCommands.jumpHandler());
        assertNotNull(teleportCommands.tphereHandler());
        assertNotNull(teleportCommands.tpallHandler());
        assertNotNull(teleportCommands.tpposHandler());

        assertNull(teleportCommands.handler("tpr"));
        assertEquals(teleportCommands.rtpHandler(), teleportCommands.handler("rtp"));
        assertEquals(teleportCommands.spawnHandler(), teleportCommands.handler("spawn"));

        SubcommandHandler spawnHandler = teleportCommands.spawnHandler();
        assertEquals("zn.teleport.spawn", spawnHandler.permission());
        assertFalse(spawnHandler.allowConsole());

        SubcommandHandler settprHandler = teleportCommands.settprHandler();
        assertEquals("zn.teleport.settpr", settprHandler.permission());
        assertTrue(settprHandler.allowConsole());
    }

    @Test
    void testExpiredTpaRequestIsTreatedAsAbsent() {
        TeleportCommands shortLived = new TeleportCommands(null, data, translator, 1L);
        List<Component> messages = new ArrayList<>();
        Player target = createPlayer(playerUuid, "Target", Set.of("zn.teleport.tpa"), messages);
        CommandSourceStack source = createSource(target);

        data.tpaRequests.put(playerUuid, new ToolkitData.TpaRequest(UUID.randomUUID(), playerUuid, false, System.currentTimeMillis() - 5_000L));
        shortLived.tpacceptHandler().execute(source, new String[] {});
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.TOOLKIT_REQUEST_EXPIRED)),
                PlainTextComponentSerializer.plainText().serialize(messages.getFirst())
        );
        assertFalse(data.tpaRequests.containsKey(playerUuid));

        messages.clear();
        data.tpaRequests.put(playerUuid, new ToolkitData.TpaRequest(UUID.randomUUID(), playerUuid, false, System.currentTimeMillis()));
        shortLived.tpdenyHandler().execute(source, new String[] {});
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.TOOLKIT_REQUEST_DENIED)),
                PlainTextComponentSerializer.plainText().serialize(messages.getFirst())
        );

        messages.clear();
        shortLived.tpdenyHandler().execute(source, new String[] {});
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.TOOLKIT_NO_REQUEST)),
                PlainTextComponentSerializer.plainText().serialize(messages.getFirst())
        );
    }

    @Test
    void testMissingArgumentsShowUsage() {
        List<Component> messages = new ArrayList<>();
        CommandSourceStack admin = createSource(createPlayer(playerUuid, "Admin", Set.of("zn.admin"), messages));
        Map<String, Component> expected = new java.util.LinkedHashMap<>();
        expected.put("tpa", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_TARGET, "tpa <player>"));
        expected.put("tpahere", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_TARGET, "tpahere <player>"));
        expected.put("tphere", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_TARGET, "tphere <player>"));
        expected.put("delhome", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_HOME, "delhome"));
        expected.put("renamehome", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_RENAMEHOME));
        expected.put("settpr", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_SETTPR));
        expected.put("tppos", Messages.of(translator, TranslationKey.TOOLKIT_USAGE_TPPOS));
        for (Map.Entry<String, Component> entry : expected.entrySet()) {
            messages.clear();
            teleportCommands.execute(admin, new String[] {entry.getKey()});
            assertEquals(1, messages.size(), entry.getKey());
            assertEquals(
                    PlainTextComponentSerializer.plainText().serialize(entry.getValue()),
                    PlainTextComponentSerializer.plainText().serialize(messages.getFirst()),
                    entry.getKey()
            );
        }

        messages.clear();
        teleportCommands.execute(admin, new String[] {"tppos", "1", "x", "3"});
        assertEquals(
                PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.TOOLKIT_USAGE_TPPOS)),
                PlainTextComponentSerializer.plainText().serialize(messages.getFirst())
        );
    }

    @Test
    void testFamilyNodesCoverRelatedTeleportActions() {
        Player homeOnly = createPlayer(playerUuid, "Home", Set.of("zn.teleport.home"), new ArrayList<>());
        assertTrue(teleportCommands.hasPermission(homeOnly, "sethome"));
        assertTrue(teleportCommands.hasPermission(homeOnly, "homes"));
        assertFalse(teleportCommands.hasPermission(homeOnly, "setwarp"));

        Player tpaOnly = createPlayer(playerUuid, "Tpa", Set.of("zn.teleport.tpa"), new ArrayList<>());
        assertTrue(teleportCommands.hasPermission(tpaOnly, "tpaccept"));
        assertFalse(teleportCommands.hasPermission(tpaOnly, "tpaall"));

        Player rtpOnly = createPlayer(playerUuid, "Rtp", Set.of("zn.teleport.rtp"), new ArrayList<>());
        assertTrue(teleportCommands.hasPermission(rtpOnly, "rtp"));
        assertTrue(teleportCommands.rtpHandler().canUse(rtpOnly));
    }

    private static ToolkitData createTestData() {
        try {
            return new ToolkitData(null, Files.createTempDirectory("toolkit"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static World createMockWorld(String name) {
        return createMockWorld(name, new int[0][]);
    }

    /** A void world with a solid block under each listed {x, y, z} standing spot, so the safe-landing check (ON by default) accepts it. */
    private static World createMockWorld(String name, int[]... standing) {
        java.util.Set<String> floors = new java.util.HashSet<>();
        for (int[] spot : standing) {
            floors.add(spot[0] + "," + (spot[1] - 1) + "," + spot[2]);
        }
        return (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[] { World.class },
                (proxy, method, args) -> {
                    if (method.getName().equals("getMinHeight")) return -64;
                    if (method.getName().equals("getMaxHeight")) return 320;
                    if (method.getName().equals("getChunkAtAsync")) return java.util.concurrent.CompletableFuture.completedFuture(null);
                    if (method.getName().equals("getBlockAt") && args.length == 3) {
                        boolean solid = floors.contains(args[0] + "," + args[1] + "," + args[2]);
                        return Proxy.newProxyInstance(org.bukkit.block.Block.class.getClassLoader(),
                                new Class<?>[] { org.bukkit.block.Block.class },
                                (b, m, a) -> switch (m.getName()) {
                                    case "getType" -> solid ? org.bukkit.Material.STONE : org.bukkit.Material.AIR;
                                    case "isPassable" -> !solid;
                                    default -> null;
                                });
                    }
                    if (method.getName().equals("getName")) return name;
                    if (method.getName().equals("equals")) return proxy == args[0];
                    if (method.getName().equals("hashCode")) return name.hashCode();
                    if (method.getName().equals("toString")) return "MockWorld[" + name + "]";
                    Class<?> returnType = method.getReturnType();
                    if (returnType == boolean.class) return false;
                    if (returnType == int.class) return 0;
                    if (returnType == long.class) return 0L;
                    if (returnType == double.class) return 0.0;
                    return null;
                }
        );
    }

    private static Player createPlayer(UUID uuid, String name, Set<String> permissions, List<Component> receivedMessages) {
        World mockWorld = createMockWorld("world");
        AtomicReference<Location> playerLocation = new AtomicReference<>(new Location(mockWorld, 0, 64, 0));

        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[] { Player.class },
                (proxy, method, args) -> {
                    String methodName = method.getName();
                    if (methodName.equals("getUniqueId")) return uuid;
                    if (methodName.equals("getName")) return name;
                    if (methodName.equals("hasPermission") && args != null && args.length > 0) {
                        return permissions.contains(args[0]);
                    }
                    if ((methodName.equals("sendMessage") || methodName.equals("sendActionBar")) && args != null && args.length > 0) {
                        if (args[0] instanceof Component c) {
                            receivedMessages.add(c);
                        }
                        return null;
                    }
                    if (methodName.equals("getLocation")) return playerLocation.get();
                    if (methodName.equals("getWorld")) return playerLocation.get().getWorld();
                    if (methodName.equals("teleportAsync") && args != null && args.length > 0) {
                        if (args[0] instanceof Location loc) {
                            playerLocation.set(loc);
                        }
                        return CompletableFuture.completedFuture(true);
                    }
                    if (methodName.equals("equals")) return proxy == args[0];
                    if (methodName.equals("hashCode")) return uuid.hashCode();
                    if (methodName.equals("toString")) return "MockPlayer[" + name + "]";
                    Class<?> returnType = method.getReturnType();
                    if (returnType == boolean.class) return false;
                    if (returnType == int.class) return 0;
                    if (returnType == long.class) return 0L;
                    if (returnType == double.class) return 0.0;
                    return null;
                }
        );
    }

    private static CommandSender createConsole(Set<String> permissions, List<Component> receivedMessages) {
        return (CommandSender) Proxy.newProxyInstance(
                CommandSender.class.getClassLoader(),
                new Class<?>[] { CommandSender.class },
                (proxy, method, args) -> {
                    String methodName = method.getName();
                    if (methodName.equals("getName")) return "CONSOLE";
                    if (methodName.equals("hasPermission") && args != null && args.length > 0) {
                        return permissions.contains(args[0]);
                    }
                    if ((methodName.equals("sendMessage") || methodName.equals("sendActionBar")) && args != null && args.length > 0) {
                        if (args[0] instanceof Component c) {
                            receivedMessages.add(c);
                        }
                        return null;
                    }
                    if (methodName.equals("equals")) return proxy == args[0];
                    if (methodName.equals("hashCode")) return System.identityHashCode(proxy);
                    if (methodName.equals("toString")) return "MockConsole";
                    Class<?> returnType = method.getReturnType();
                    if (returnType == boolean.class) return false;
                    if (returnType == int.class) return 0;
                    if (returnType == long.class) return 0L;
                    return null;
                }
        );
    }

    private static CommandSourceStack createSource(CommandSender sender) {
        return (CommandSourceStack) Proxy.newProxyInstance(
                CommandSourceStack.class.getClassLoader(),
                new Class<?>[] { CommandSourceStack.class },
                (proxy, method, args) -> {
                    if (method.getName().equals("getSender")) return sender;
                    if (method.getName().equals("equals")) return proxy == args[0];
                    if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
                    if (method.getName().equals("toString")) return "MockCommandSourceStack";
                    Class<?> returnType = method.getReturnType();
                    if (returnType == boolean.class) return false;
                    if (returnType == int.class) return 0;
                    if (returnType == long.class) return 0L;
                    return null;
                }
        );
    }

    @Test
    void testBackCooldownEnforcedAndBypassed() throws Exception {
        ToolkitData localData = createTestData();
        World world = createMockWorld("world", new int[] {50, 70, 50});
        Location backLoc = new Location(world, 50, 70, 50);
        Location startLoc = new Location(world, 0, 64, 0);

        NexusConfig.ToolkitSettings settings = new NexusConfig.ToolkitSettings(
                100, 100, -1000, 1000, 120L,
                0, true, true, true, false, 15, true, 60);
        ZellysNexus plugin = allocatePlugin(translator, createMockWorld("world"), settings);
        TeleportCommands commands = new TeleportCommands(plugin, localData, translator);

        UUID id = UUID.randomUUID();
        localData.backLocations.put(id, backLoc);
        List<Component> msgs = new ArrayList<>();
        AtomicReference<Location> locRef = new AtomicReference<>(new Location(world, 0, 64, 0));
        Player player = createWarmupPlayer(id, "BackPlayer", Set.of("zn.teleport.back"), msgs, locRef, new AtomicReference<>(20.0), new ArrayDeque<>());

        commands.execute(createSource(player), new String[] {"back"});
        assertEquals(backLoc, locRef.get());

        locRef.set(startLoc);
        msgs.clear();
        commands.execute(createSource(player), new String[] {"back"});
        assertEquals(startLoc, locRef.get());
        assertFalse(msgs.isEmpty());

        Player bypass = createWarmupPlayer(id, "BackPlayer", Set.of("zn.teleport.back", "zn.toolkit.bypass.cooldown"), msgs, locRef, new AtomicReference<>(20.0), new ArrayDeque<>());
        commands.execute(createSource(bypass), new String[] {"back"});
        assertEquals(backLoc, locRef.get());
    }

    @Test
    void testBackRefusesAPlaceWithNoSafeSpotAndKeepsThePlayerWhereTheyAre() throws Exception {
        ToolkitData localData = createTestData();
        World world = createMockWorld("world");
        Location deathSpot = new Location(world, 50, 70, 50);
        NexusConfig.ToolkitSettings settings = new NexusConfig.ToolkitSettings(
                100, 100, -1000, 1000, 120L,
                0, true, true, true, false, 0, true, 60);
        ZellysNexus plugin = allocatePlugin(translator, world, settings);
        TeleportCommands commands = new TeleportCommands(plugin, localData, translator);

        UUID id = UUID.randomUUID();
        localData.backLocations.put(id, deathSpot);
        List<Component> msgs = new ArrayList<>();
        Location start = new Location(world, 0, 64, 0);
        AtomicReference<Location> locRef = new AtomicReference<>(start);
        Player player = createWarmupPlayer(id, "Burned", Set.of("zn.teleport.back"), msgs, locRef, new AtomicReference<>(20.0), new ArrayDeque<>());

        commands.execute(createSource(player), new String[] {"back"});

        assertEquals(start, locRef.get(), "no floor under the saved spot: nobody is teleported into it");
        assertEquals(1, msgs.size());
        assertEquals(PlainTextComponentSerializer.plainText().serialize(Messages.of(translator, TranslationKey.TELEPORT_NO_SAFE_SPOT)),
                PlainTextComponentSerializer.plainText().serialize(msgs.getFirst()));
    }

    @Test
    void testRtpCooldownAndRangeBounds() throws Exception {
        ToolkitData localData = createTestData();
        localData.setTprRange(200, 300);
        World world = createMockWorld("world");

        NexusConfig.ToolkitSettings settings = new NexusConfig.ToolkitSettings(
                100, 100, 200, 300, 120L,
                0, true, true, true, false, 10, true, 20);
        ZellysNexus plugin = allocatePlugin(translator, world, settings);
        TeleportCommands commands = new TeleportCommands(plugin, localData, translator);

        UUID id = UUID.randomUUID();
        List<Component> msgs = new ArrayList<>();
        AtomicReference<Location> locRef = new AtomicReference<>(new Location(world, 0, 64, 0));
        Player player = createWarmupPlayer(id, "RtpPlayer", Set.of("zn.teleport.rtp"), msgs, locRef, new AtomicReference<>(20.0), new ArrayDeque<>());

        commands.execute(createSource(player), new String[] {"rtp"});
        Location firstTarget = locRef.get();
        assertTrue(firstTarget.getX() >= 200.0 && firstTarget.getX() <= 301.0);
        assertTrue(firstTarget.getZ() >= 200.0 && firstTarget.getZ() <= 301.0);

        locRef.set(new Location(world, 0, 64, 0));
        msgs.clear();
        commands.execute(createSource(player), new String[] {"rtp"});
        assertEquals(0.0, locRef.get().getX());
        assertFalse(msgs.isEmpty());

        Player bypass = createWarmupPlayer(id, "RtpPlayer", Set.of("zn.teleport.rtp", "zn.toolkit.bypass.cooldown"), msgs, locRef, new AtomicReference<>(20.0), new ArrayDeque<>());
        commands.execute(createSource(bypass), new String[] {"rtp"});
        assertTrue(locRef.get().getX() >= 200.0 && locRef.get().getX() <= 301.0);
    }

    @Test
    void testWarmupCompletesAndRespectsCancelFlagsAndBypass() throws Exception {
        World world = createMockWorld("world", new int[] {120, 72, -80});
        Location spawnLoc = new Location(world, 120, 72, -80);

        NexusConfig.ToolkitSettings strict = new NexusConfig.ToolkitSettings(
                100, 100, -1000, 1000, 120L,
                1, true, true, true, false, 0, true, 0);
        ZellysNexus strictPlugin = allocatePlugin(translator, world, strict);
        ToolkitData data1 = createTestData();
        data1.spawnData.put("world", spawnLoc);
        TeleportCommands cmdStrict = new TeleportCommands(strictPlugin, data1, translator);

        Deque<Runnable> tasksMove = new ArrayDeque<>();
        List<Component> msgsMove = new ArrayList<>();
        AtomicReference<Location> locMove = new AtomicReference<>(new Location(world, 0, 64, 0));
        Player mover = createWarmupPlayer(UUID.randomUUID(), "Mover", Set.of("zn.teleport.spawn"), msgsMove, locMove, new AtomicReference<>(20.0), tasksMove);
        cmdStrict.execute(createSource(mover), new String[] {"spawn"});
        assertEquals(0.0, locMove.get().getX());
        assertFalse(tasksMove.isEmpty());
        locMove.set(new Location(world, 5, 64, 0));
        tasksMove.removeFirst().run();
        assertTrue(tasksMove.isEmpty());
        assertEquals(5.0, locMove.get().getX());

        Deque<Runnable> tasksDmg = new ArrayDeque<>();
        AtomicReference<Location> locDmg = new AtomicReference<>(new Location(world, 0, 64, 0));
        AtomicReference<Double> hpDmg = new AtomicReference<>(20.0);
        Player hurt = createWarmupPlayer(UUID.randomUUID(), "Hurt", Set.of("zn.teleport.spawn"), new ArrayList<>(), locDmg, hpDmg, tasksDmg);
        cmdStrict.execute(createSource(hurt), new String[] {"spawn"});
        assertFalse(tasksDmg.isEmpty());
        hpDmg.set(14.0);
        tasksDmg.removeFirst().run();
        assertTrue(tasksDmg.isEmpty());
        assertEquals(0.0, locDmg.get().getX());

        NexusConfig.ToolkitSettings lenient = new NexusConfig.ToolkitSettings(
                100, 100, -1000, 1000, 120L,
                1, false, false, true, false, 0, true, 0);
        ZellysNexus lenientPlugin = allocatePlugin(translator, world, lenient);
        TeleportCommands cmdLenient = new TeleportCommands(lenientPlugin, data1, translator);
        Deque<Runnable> tasksOk = new ArrayDeque<>();
        AtomicReference<Location> locOk = new AtomicReference<>(new Location(world, 0, 64, 0));
        AtomicReference<Double> hpOk = new AtomicReference<>(20.0);
        Player survivor = createWarmupPlayer(UUID.randomUUID(), "Survivor", Set.of("zn.teleport.spawn"), new ArrayList<>(), locOk, hpOk, tasksOk);
        cmdLenient.execute(createSource(survivor), new String[] {"spawn"});
        locOk.set(new Location(world, 4, 64, 0));
        hpOk.set(10.0);
        while (!tasksOk.isEmpty()) {
            tasksOk.removeFirst().run();
        }
        assertEquals(spawnLoc, locOk.get());

        Deque<Runnable> tasksBypass = new ArrayDeque<>();
        AtomicReference<Location> locBypass = new AtomicReference<>(new Location(world, 0, 64, 0));
        Player bypass = createWarmupPlayer(UUID.randomUUID(), "Bypass", Set.of("zn.teleport.spawn", "zn.toolkit.bypass.warmup"), new ArrayList<>(), locBypass, new AtomicReference<>(20.0), tasksBypass);
        cmdStrict.execute(createSource(bypass), new String[] {"spawn"});
        assertEquals(spawnLoc, locBypass.get());
        assertTrue(tasksBypass.isEmpty());
    }

    private static ZellysNexus allocatePlugin(
            Translator translator, World world, NexusConfig.ToolkitSettings settings) throws Exception {
        Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Unsafe unsafe = (Unsafe) unsafeField.get(null);
        ZellysNexus plugin = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);

        Field trField = ZellysNexus.class.getDeclaredField("translator");
        trField.setAccessible(true);
        trField.set(plugin, translator);

        RegionScheduler regionScheduler = (RegionScheduler) Proxy.newProxyInstance(
                RegionScheduler.class.getClassLoader(),
                new Class<?>[] { RegionScheduler.class },
                (proxy, method, args) -> null);

        org.bukkit.plugin.PluginManager pluginManager = (org.bukkit.plugin.PluginManager) Proxy.newProxyInstance(
                org.bukkit.plugin.PluginManager.class.getClassLoader(),
                new Class<?>[] { org.bukkit.plugin.PluginManager.class },
                (proxy, method, args) -> null);

        Server server = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[] { Server.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "isOwnedByCurrentRegion" -> true;
                    case "getRegionScheduler" -> regionScheduler;
                    case "getPluginManager" -> pluginManager;
                    case "getWorlds" -> List.of(world);
                    default -> {
                        Class<?> rt = method.getReturnType();
                        if (rt == boolean.class) yield false;
                        if (rt == int.class) yield 0;
                        if (rt == long.class) yield 0L;
                        if (rt == double.class) yield 0.0;
                        yield null;
                    }
                });

        Field serverField = org.bukkit.plugin.java.JavaPlugin.class.getDeclaredField("server");
        serverField.setAccessible(true);
        serverField.set(plugin, server);

        NexusConfig cfg = new NexusConfig(
                0, "en", true, true, false, false, false, false,
                Map.of("toolkit", true),
                null, null, settings, null, null, null, null, null, null, null, null, null);
        Field cfgField = ZellysNexus.class.getDeclaredField("config");
        cfgField.setAccessible(true);
        cfgField.set(plugin, cfg);
        return plugin;
    }

    @SuppressWarnings("unchecked")
    private static Player createWarmupPlayer(
            UUID uuid,
            String name,
            Set<String> permissions,
            List<Component> receivedMessages,
            AtomicReference<Location> playerLocation,
            AtomicReference<Double> health,
            Deque<Runnable> delayedTasks) {
        ScheduledTask scheduledTask = (ScheduledTask) Proxy.newProxyInstance(
                ScheduledTask.class.getClassLoader(),
                new Class<?>[] { ScheduledTask.class },
                (proxy, method, args) -> null);

        EntityScheduler scheduler = (EntityScheduler) Proxy.newProxyInstance(
                EntityScheduler.class.getClassLoader(),
                new Class<?>[] { EntityScheduler.class },
                (proxy, method, args) -> {
                    if (method.getName().equals("runDelayed") && args != null && args.length >= 2 && args[1] instanceof Consumer<?> taskConsumer) {
                        Consumer<ScheduledTask> typed = (Consumer<ScheduledTask>) taskConsumer;
                        delayedTasks.add(() -> typed.accept(scheduledTask));
                        return scheduledTask;
                    }
                    if (method.getName().equals("run") && args != null && args.length >= 2 && args[1] instanceof Consumer<?> taskConsumer) {
                        ((Consumer<ScheduledTask>) taskConsumer).accept(scheduledTask);
                        return scheduledTask;
                    }
                    return null;
                });

        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[] { Player.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> uuid;
                    case "getName" -> name;
                    case "hasPermission" -> args != null && args.length > 0 && permissions.contains(args[0]);
                    case "sendMessage", "sendActionBar" -> {
                        if (args != null && args.length > 0 && args[0] instanceof Component c) {
                            receivedMessages.add(c);
                        }
                        yield null;
                    }
                    case "getLocation" -> playerLocation.get();
                    case "getWorld" -> playerLocation.get().getWorld();
                    case "getHealth" -> health.get();
                    case "isOnline" -> true;
                    case "getScheduler" -> scheduler;
                    case "teleportAsync" -> {
                        if (args != null && args.length > 0 && args[0] instanceof Location loc) {
                            playerLocation.set(loc);
                        }
                        yield CompletableFuture.completedFuture(true);
                    }
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> uuid.hashCode();
                    case "toString" -> "MockPlayer[" + name + "]";
                    default -> {
                        Class<?> rt = method.getReturnType();
                        if (rt == boolean.class) yield false;
                        if (rt == int.class) yield 0;
                        if (rt == long.class) yield 0L;
                        if (rt == double.class) yield 0.0;
                        yield null;
                    }
                });
    }
}
