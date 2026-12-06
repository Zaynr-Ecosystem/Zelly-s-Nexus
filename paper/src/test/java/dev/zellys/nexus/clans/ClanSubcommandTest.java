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
package dev.zellys.nexus.clans;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.tab.TabService;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.threadedregions.scheduler.EntityScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.bukkit.scoreboard.Team;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

class ClanSubcommandTest {

    @Test
    void mutedMembersCannotUseClanChatUntilUnmuted(@TempDir Path tempDir) throws Exception {
        ClanService service = new ClanService(new YamlStore(tempDir.resolve("clans-mute.yml")));
        Map<String, Player> online = new HashMap<>();
        Server server = mockServer(online, new HashMap<>());
        Translator en = new Translator("en");
        ZellysNexus plugin = allocatePlugin(tempDir, en, server, service);
        UUID ownerId = new UUID(0, 1);
        UUID memberId = new UUID(0, 2);
        List<Component> ownerMsgs = new ArrayList<>();
        List<Component> memberMsgs = new ArrayList<>();
        Player owner = mockPlayer(ownerId, "Owner", Set.of("zn.clans.player"), server, ownerMsgs, new AtomicInteger(), new AtomicReference<>(), new ArrayDeque<>(), new AtomicReference<>());
        Player member = mockPlayer(memberId, "Member", Set.of("zn.clans.player"), server, memberMsgs, new AtomicInteger(), new AtomicReference<>(), new ArrayDeque<>(), new AtomicReference<>());
        online.put("Owner", owner);
        online.put("Member", member);
        service.create(ownerId, "North");
        service.invite(ownerId, memberId);
        service.accept(memberId);
        ClanSubcommand cmd = new ClanSubcommand(plugin, () -> en, service, null);

        org.bukkit.Server before = swapServer(server);
        try {
            cmd.execute(source(owner), new String[]{"mute", "Member"});
            ownerMsgs.clear();
            memberMsgs.clear();
            cmd.execute(source(member), new String[]{"chat", "secret-line"});
            assertTrue(ownerMsgs.stream().noneMatch(m -> plain(m).contains("secret-line")), "muted line reached the clan");
            assertContainsText(memberMsgs, "muted");

            cmd.execute(source(owner), new String[]{"unmute", "Member"});
            cmd.execute(source(member), new String[]{"chat", "hello-again"});
            assertContainsText(ownerMsgs, "hello-again");
        } finally {
            swapServer(before);
        }
    }

    @Test
    void sendsLocalizedLimitErrorsInEnglishAndSpanish(@TempDir Path tempDir) throws Exception {
        ClanService service = new ClanService(new YamlStore(tempDir.resolve("clans.yml")));
        service.update(new NexusConfig.ClanSettings(120L, 12, false, 4, 6, 2, 15, 3, 1, 1));

        Translator en = new Translator("en");
        Translator es = new Translator("es");
        AtomicReference<Translator> currentTranslator = new AtomicReference<>(en);

        UUID ownerId = UUID.randomUUID();
        UUID invitee1Id = UUID.randomUUID();
        UUID invitee2Id = UUID.randomUUID();
        UUID allyOwnerId = UUID.randomUUID();
        UUID rivalOwnerId = UUID.randomUUID();
        UUID thirdOwnerId = UUID.randomUUID();

        Map<String, Player> online = new HashMap<>();
        Server server = mockServer(online, new HashMap<>());
        ZellysNexus plugin = allocatePlugin(tempDir, en, server, service);

        List<Component> ownerMsgs = new ArrayList<>();
        AtomicInteger ownerLevel = new AtomicInteger(0);
        Player owner = mockPlayer(ownerId, "Owner", Set.of("zn.clans.player"), server, ownerMsgs, ownerLevel, new AtomicReference<>(null), new ArrayDeque<>(), new AtomicReference<>());
        List<Component> inv1Msgs = new ArrayList<>();
        Player invitee1 = mockPlayer(invitee1Id, "InvOne", Set.of("zn.clans.player"), server, inv1Msgs, new AtomicInteger(0), new AtomicReference<>(null), new ArrayDeque<>(), new AtomicReference<>());
        List<Component> inv2Msgs = new ArrayList<>();
        Player invitee2 = mockPlayer(invitee2Id, "InvTwo", Set.of("zn.clans.player"), server, inv2Msgs, new AtomicInteger(0), new AtomicReference<>(null), new ArrayDeque<>(), new AtomicReference<>());
        online.put("Owner", owner);
        online.put("InvOne", invitee1);
        online.put("InvTwo", invitee2);

        ClanSubcommand cmd = new ClanSubcommand(plugin, currentTranslator::get, service, null);

        cmd.execute(source(owner), new String[]{"create", "Abc"});
        assertContainsText(ownerMsgs, "4");
        assertContainsText(ownerMsgs, "12");

        ownerMsgs.clear();
        currentTranslator.set(es);
        cmd.execute(source(owner), new String[]{"create", "Abc"});
        assertContainsText(ownerMsgs, "4");
        assertContainsText(ownerMsgs, "12");

        currentTranslator.set(en);
        ownerMsgs.clear();
        ownerLevel.set(5);
        cmd.execute(source(owner), new String[]{"create", "AlphaClan"});
        assertNotNull(service.clanOf(ownerId));
        assertEquals(5, ownerLevel.get());

        ownerMsgs.clear();
        cmd.execute(source(owner), new String[]{"rename", "No"});
        assertContainsText(ownerMsgs, "4");
        assertContainsText(ownerMsgs, "12");

        cmd.execute(source(owner), new String[]{"invite", "InvOne"});
        cmd.execute(source(owner), new String[]{"invite", "InvTwo"});
        cmd.execute(source(invitee1), new String[]{"accept"});

        inv2Msgs.clear();
        cmd.execute(source(invitee2), new String[]{"accept"});
        assertContainsText(inv2Msgs, "2");

        ownerMsgs.clear();
        cmd.execute(source(owner), new String[]{"invite", "InvTwo"});
        assertContainsText(ownerMsgs, "2");

        service.create(allyOwnerId, "BetaClan");
        service.create(rivalOwnerId, "GammaClan");
        service.create(thirdOwnerId, "DeltaClan");

        cmd.execute(source(owner), new String[]{"ally", "add", "BetaClan"});
        ownerMsgs.clear();
        cmd.execute(source(owner), new String[]{"ally", "add", "GammaClan"});
        assertContainsText(ownerMsgs, "1");

        cmd.execute(source(owner), new String[]{"rival", "add", "GammaClan"});
        ownerMsgs.clear();
        cmd.execute(source(owner), new String[]{"rival", "add", "DeltaClan"});
        assertContainsText(ownerMsgs, "1");
    }

    @Test
    void homeWarmupAndMaxTagLengthFollowConfig(@TempDir Path tempDir) throws Exception {
        World world = mockWorld("world");
        Location homeLoc = new Location(world, 300, 75, -120);
        Location startLoc = new Location(world, 0, 64, 0);

        ClanService service = new ClanService(new YamlStore(tempDir.resolve("clans-home.yml")));
        service.update(new NexusConfig.ClanSettings(120L, 16, false, 3, 4, 10, 0, 2, 3, 5));

        Map<String, Component> teamPrefixes = new HashMap<>();
        Server server = mockServer(Map.of(), teamPrefixes);
        Translator en = new Translator("en");
        ZellysNexus plugin = allocatePlugin(tempDir, en, server, service);

        UUID ownerId = UUID.randomUUID();
        service.create(ownerId, "LongClanName");
        service.setHome(ownerId, homeLoc);

        Deque<Runnable> tasks = new ArrayDeque<>();
        List<Component> msgs = new ArrayList<>();
        AtomicReference<Location> locRef = new AtomicReference<>(startLoc);
        AtomicReference<Component> tabNameRef = new AtomicReference<>();
        Player owner = mockPlayer(ownerId, "HomeOwner", Set.of("zn.clans.player"), server, msgs, new AtomicInteger(0), locRef, tasks, tabNameRef);

        TabService tabService = new TabService(plugin, "0.1.0", new NexusConfig.TabSettings(100L, BossBar.Color.BLUE, BossBar.Overlay.PROGRESS));
        tabService.refresh(owner);
        assertEquals("[Long] HomeOwner (0ms)", plain(tabNameRef.get()));
        assertTrue(teamPrefixes.values().stream().map(ClanSubcommandTest::plain).anyMatch("[Long] "::equals));

        ClanSubcommand cmd = new ClanSubcommand(plugin, () -> en, service, null);
        cmd.execute(source(owner), new String[]{"home"});
        assertEquals(startLoc, locRef.get());
        assertFalse(tasks.isEmpty());
        while (!tasks.isEmpty()) {
            tasks.removeFirst().run();
        }
        assertEquals(homeLoc, locRef.get());

        locRef.set(startLoc);
        Player bypass = mockPlayer(ownerId, "HomeOwner", Set.of("zn.clans.player", "zn.toolkit.bypass.warmup"), server, new ArrayList<>(), new AtomicInteger(0), locRef, tasks, tabNameRef);
        cmd.execute(source(bypass), new String[]{"home"});
        assertEquals(homeLoc, locRef.get());
        assertTrue(tasks.isEmpty());
    }

    @Test
    void validatesNegativeCreationCostToZero(@TempDir Path tempDir) throws Exception {
        Path clansDir = dev.zellys.nexus.config.ModuleLayout.moduleDir(tempDir, "clans");
        Files.createDirectories(clansDir);
        Files.writeString(clansDir.resolve("config.yml"), """
                clans:
                  membership:
                    creation-cost: -50
                """);
        NexusConfig loaded = NexusConfig.load(tempDir.toFile(), new YamlConfiguration());
        assertEquals(0, loaded.clans().creationCost());
    }

    @Test
    void failedClanActionsSayWhyAndWhatToDo(@TempDir Path tempDir) throws Exception {
        ClanService service = new ClanService(new YamlStore(tempDir.resolve("clans-fail.yml")));
        Map<String, Player> online = new HashMap<>();
        Server server = mockServer(online, new HashMap<>());
        Translator en = new Translator("en");
        ZellysNexus plugin = allocatePlugin(tempDir, en, server, service);
        UUID ownerId = new UUID(0, 1);
        List<Component> ownerMsgs = new ArrayList<>();
        List<Component> otherMsgs = new ArrayList<>();
        Player owner = mockPlayer(ownerId, "Owner", Set.of("zn.clans.player"), server, ownerMsgs, new AtomicInteger(), new AtomicReference<>(), new ArrayDeque<>(), new AtomicReference<>());
        Player other = mockPlayer(new UUID(0, 2), "Other", Set.of("zn.clans.player"), server, otherMsgs, new AtomicInteger(), new AtomicReference<>(), new ArrayDeque<>(), new AtomicReference<>());
        service.create(ownerId, "North");
        ClanSubcommand command = new ClanSubcommand(plugin, () -> en, service, null);

        command.execute(source(owner), new String[] {"leave"});
        assertContainsText(ownerMsgs, "/zn clans disband");
        assertNotNull(service.clanOf(ownerId));

        command.execute(source(other), new String[] {"leave"});
        assertContainsText(otherMsgs, "You have no clan");
        for (ClanService.ClanResult result : ClanService.ClanResult.values()) {
            assertNotNull(ClanSubcommand.failureKey(result), result.name());
        }
    }

    private static void assertContainsText(List<Component> messages, String needle) {
        assertFalse(messages.isEmpty(), "Expected at least one message containing " + needle);
        String combined = messages.stream().map(ClanSubcommandTest::plain).reduce("", (a, b) -> a + "\n" + b);
        assertTrue(combined.contains(needle), "Expected message containing '" + needle + "' but got: " + combined);
    }

    private static String plain(Component component) {
        return component == null ? "" : PlainTextComponentSerializer.plainText().serialize(component);
    }

    private static ZellysNexus allocatePlugin(Path dataDir, Translator translator, Server server, ClanService service) throws Exception {
        Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Unsafe unsafe = (Unsafe) unsafeField.get(null);
        ZellysNexus plugin = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);

        Field trField = ZellysNexus.class.getDeclaredField("translator");
        trField.setAccessible(true);
        trField.set(plugin, translator);

        Field serverField = org.bukkit.plugin.java.JavaPlugin.class.getDeclaredField("server");
        serverField.setAccessible(true);
        serverField.set(plugin, server);

        Field dataField = org.bukkit.plugin.java.JavaPlugin.class.getDeclaredField("dataFolder");
        dataField.setAccessible(true);
        dataField.set(plugin, dataDir.toFile());

        plugin.setClanService(service);
        return plugin;
    }

    private static Server swapServer(Server next) throws Exception {
        Field field = org.bukkit.Bukkit.class.getDeclaredField("server");
        field.setAccessible(true);
        Server before = (Server) field.get(null);
        field.set(null, next);
        return before;
    }

    private static Server mockServer(Map<String, Player> playersByName, Map<String, Component> capturedTeamPrefixes) {
        Scoreboard scoreboard = (Scoreboard) Proxy.newProxyInstance(
                Scoreboard.class.getClassLoader(),
                new Class<?>[]{Scoreboard.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getTeam") || method.getName().equals("registerNewTeam")) {
                        String name = (String) args[0];
                        return Proxy.newProxyInstance(
                                Team.class.getClassLoader(),
                                new Class<?>[]{Team.class},
                                (tp, tm, ta) -> {
                                    if (tm.getName().equals("prefix") && ta != null && ta.length == 1 && ta[0] instanceof Component c) {
                                        capturedTeamPrefixes.put(name, c);
                                    } else if (tm.getName().equals("prefix") && (ta == null || ta.length == 0)) {
                                        return capturedTeamPrefixes.get(name);
                                    }
                                    return defaultValue(tm.getReturnType());
                                });
                    }
                    return defaultValue(method.getReturnType());
                });
        ScoreboardManager scoreboardManager = (ScoreboardManager) Proxy.newProxyInstance(
                ScoreboardManager.class.getClassLoader(),
                new Class<?>[]{ScoreboardManager.class},
                (proxy, method, args) -> "getMainScoreboard".equals(method.getName()) ? scoreboard : defaultValue(method.getReturnType()));
        org.bukkit.plugin.PluginManager pluginManager = (org.bukkit.plugin.PluginManager) Proxy.newProxyInstance(
                org.bukkit.plugin.PluginManager.class.getClassLoader(),
                new Class<?>[]{org.bukkit.plugin.PluginManager.class},
                (proxy, method, args) -> defaultValue(method.getReturnType()));

        return (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "isOwnedByCurrentRegion" -> true;
                    case "getPlayerExact" -> args != null && args.length > 0 ? playersByName.get(args[0]) : null;
                    case "getPlayer" -> args == null ? null : playersByName.values().stream()
                            .filter(p -> p.getUniqueId().equals(args[0])).findFirst().orElse(null);
                    case "getOnlinePlayers" -> Collections.unmodifiableCollection(playersByName.values());
                    case "getMaxPlayers" -> 20;
                    case "getTPS" -> new double[]{20.0, 20.0, 20.0};
                    case "getScoreboardManager" -> scoreboardManager;
                    case "getPluginManager" -> pluginManager;
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static World mockWorld(String name) {
        return (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[]{World.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getName" -> name;
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> name.hashCode();
                    case "toString" -> "MockWorld[" + name + "]";
                    default -> defaultValue(method.getReturnType());
                });
    }

    @SuppressWarnings("unchecked")
    private static Player mockPlayer(
            UUID uuid,
            String name,
            Set<String> permissions,
            Server server,
            List<Component> messages,
            AtomicInteger level,
            AtomicReference<Location> location,
            Deque<Runnable> delayedTasks,
            AtomicReference<Component> playerListName) {
        ScheduledTask scheduledTask = (ScheduledTask) Proxy.newProxyInstance(
                ScheduledTask.class.getClassLoader(),
                new Class<?>[]{ScheduledTask.class},
                (proxy, method, args) -> defaultValue(method.getReturnType()));
        EntityScheduler scheduler = (EntityScheduler) Proxy.newProxyInstance(
                EntityScheduler.class.getClassLoader(),
                new Class<?>[]{EntityScheduler.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("runDelayed") && args != null && args.length >= 2 && args[1] instanceof Consumer<?> taskConsumer) {
                        Consumer<ScheduledTask> typed = (Consumer<ScheduledTask>) taskConsumer;
                        delayedTasks.add(() -> typed.accept(scheduledTask));
                        return scheduledTask;
                    }
                    return defaultValue(method.getReturnType());
                });

        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> uuid;
                    case "getName" -> name;
                    case "getServer" -> server;
                    case "hasPermission" -> args != null && args.length > 0 && permissions.contains(args[0]);
                    case "sendMessage", "sendActionBar" -> {
                        if (args != null && args.length > 0 && args[0] instanceof Component c) {
                            messages.add(c);
                        }
                        yield null;
                    }
                    case "getLevel" -> level.get();
                    case "setLevel" -> {
                        if (args != null && args.length > 0 && args[0] instanceof Integer v) {
                            level.set(v);
                        }
                        yield null;
                    }
                    case "getLocation" -> location.get();
                    case "getWorld" -> location.get() != null ? location.get().getWorld() : null;
                    case "getHealth" -> 20.0;
                    case "isOnline" -> true;
                    case "getScheduler" -> scheduler;
                    case "teleportAsync" -> {
                        if (args != null && args.length > 0 && args[0] instanceof Location loc) {
                            location.set(loc);
                        }
                        yield CompletableFuture.completedFuture(true);
                    }
                    case "playerListName" -> {
                        if (args != null && args.length == 1 && args[0] instanceof Component c) {
                            playerListName.set(c);
                        }
                        yield playerListName.get();
                    }
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> uuid.hashCode();
                    case "toString" -> "MockPlayer[" + name + "]";
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static CommandSourceStack source(Player sender) {
        return (CommandSourceStack) Proxy.newProxyInstance(
                CommandSourceStack.class.getClassLoader(),
                new Class<?>[]{CommandSourceStack.class},
                (proxy, method, args) -> "getSender".equals(method.getName()) ? sender : defaultValue(method.getReturnType()));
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
