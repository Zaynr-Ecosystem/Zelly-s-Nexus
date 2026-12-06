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
package dev.zellys.nexus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.antibot.AntibotService;
import dev.zellys.nexus.auth.AuthSecurity;
import dev.zellys.nexus.clans.ClanService;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.join.JoinModule;
import dev.zellys.nexus.join.JoinService;
import dev.zellys.nexus.servercontrol.ServerControlModule;
import dev.zellys.nexus.servercontrol.ServerControlService;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.ToolkitListener;
import io.papermc.paper.threadedregions.scheduler.AsyncScheduler;
import io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.WeatherType;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.ServicesManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.Messenger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

final class ShutdownAndAsyncIoTest {

    @TempDir
    Path tempDir;

    private final List<Runnable> asyncQueue = new ArrayList<>();
    private final AtomicInteger globalCancelled = new AtomicInteger();
    private final AtomicInteger asyncCancelled = new AtomicInteger();

    private ZellysNexus plugin;
    private Server server;
    private World world;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() throws Exception {
        resetBukkitServer();
        asyncQueue.clear();
        globalCancelled.set(0);
        asyncCancelled.set(0);

        world = (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[]{World.class},
                (p, m, args) -> "getName".equals(m.getName()) ? "world" : defaultValue(m.getReturnType()));

        GlobalRegionScheduler globalScheduler = (GlobalRegionScheduler) Proxy.newProxyInstance(
                GlobalRegionScheduler.class.getClassLoader(),
                new Class<?>[]{GlobalRegionScheduler.class},
                (p, m, args) -> {
                    if ("cancelTasks".equals(m.getName())) {
                        globalCancelled.incrementAndGet();
                    }
                    return null;
                });

        AsyncScheduler asyncScheduler = (AsyncScheduler) Proxy.newProxyInstance(
                AsyncScheduler.class.getClassLoader(),
                new Class<?>[]{AsyncScheduler.class},
                (p, m, args) -> {
                    if ("runNow".equals(m.getName()) && args != null && args.length >= 2) {
                        Consumer<Object> consumer = (Consumer<Object>) args[1];
                        asyncQueue.add(() -> consumer.accept(null));
                    } else if ("cancelTasks".equals(m.getName())) {
                        asyncCancelled.incrementAndGet();
                    }
                    return null;
                });

        PluginManager pluginManager = (PluginManager) Proxy.newProxyInstance(
                PluginManager.class.getClassLoader(),
                new Class<?>[]{PluginManager.class},
                (p, m, args) -> defaultValue(m.getReturnType()));

        ServicesManager servicesManager = (ServicesManager) Proxy.newProxyInstance(
                ServicesManager.class.getClassLoader(),
                new Class<?>[]{ServicesManager.class},
                (p, m, args) -> defaultValue(m.getReturnType()));

        Messenger messenger = (Messenger) Proxy.newProxyInstance(
                Messenger.class.getClassLoader(),
                new Class<?>[]{Messenger.class},
                (p, m, args) -> defaultValue(m.getReturnType()));

        server = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getGlobalRegionScheduler" -> globalScheduler;
                    case "getAsyncScheduler" -> asyncScheduler;
                    case "getPluginManager" -> pluginManager;
                    case "getServicesManager" -> servicesManager;
                    case "getMessenger" -> messenger;
                    case "getOnlinePlayers" -> Collections.emptyList();
                    case "getWorlds" -> List.of(world);
                    case "getLogger" -> Logger.getLogger("ShutdownAsyncTest");
                    case "getName" -> "TestServer";
                    case "getVersion" -> "26.3";
                    default -> defaultValue(m.getReturnType());
                });

        Field serverStatic = Bukkit.class.getDeclaredField("server");
        serverStatic.setAccessible(true);
        serverStatic.set(null, server);

        Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Unsafe unsafe = (Unsafe) unsafeField.get(null);
        plugin = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);

        setField(ZellysNexus.class, plugin, "translator", new Translator("en"));
        setField(ZellysNexus.class, plugin, "moduleListeners", new ConcurrentHashMap<>());
        setField(ZellysNexus.class, plugin, "reloadListeners", new ArrayList<>());
        setField(ZellysNexus.class, plugin, "moduleReloadHooks", new ConcurrentHashMap<>());
        setField(ZellysNexus.class, plugin, "eraseHooks", new ConcurrentHashMap<>());
        setField(JavaPlugin.class, plugin, "dataFolder", tempDir.toFile());
        setField(JavaPlugin.class, plugin, "logger", Logger.getLogger("ShutdownAsyncTest"));
        setField(JavaPlugin.class, plugin, "server", server);
        setField(JavaPlugin.class, plugin, "description",
                new PluginDescriptionFile("ZellysNexus", "0.1.0", "dev.zellys.nexus.ZellysNexus"));
    }

    @AfterEach
    void tearDown() {
        JoinModule.disable();
        ServerControlModule.disable();
        dev.zellys.nexus.toolkit.ToolkitModule.disable();
        dev.zellys.nexus.dialog.DialogActionGuard.clearAll();
        resetBukkitServer();
    }

    @Test
    void onDisableCancelsGlobalAndAsyncTasksAndClearsReloadHooks() throws Exception {
        plugin.onReload(() -> {});
        plugin.onModuleReload("chat", () -> {});

        plugin.onDisable();

        assertEquals(1, globalCancelled.get(), "GlobalRegionScheduler.cancelTasks(plugin) must be called in onDisable");
        assertEquals(1, asyncCancelled.get(), "AsyncScheduler.cancelTasks(plugin) must be called in onDisable");

        Field reloadListeners = ZellysNexus.class.getDeclaredField("reloadListeners");
        reloadListeners.setAccessible(true);
        assertTrue(((List<?>) reloadListeners.get(plugin)).isEmpty());

        Field reloadHooks = ZellysNexus.class.getDeclaredField("moduleReloadHooks");
        reloadHooks.setAccessible(true);
        assertTrue(((Map<?, ?>) reloadHooks.get(plugin)).isEmpty());
    }

    @Test
    void toolkitQuitOffloadsLastSeenSaveAndClearsTransientPlayerMaps() {
        ToolkitData data = new ToolkitData(plugin);
        ToolkitListener listener = new ToolkitListener(plugin, data);
        UUID id = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        Player player = mockPlayer(id, "Quitter");

        data.backLocations.put(id, new Location(world, 1, 64, 1));
        data.lastMessager.put(id, other);
        data.lastMessager.put(other, id);
        data.rtoggle.put(id, other);
        data.rtoggle.put(other, id);
        data.afk.add(id);
        data.unlimited.add(id);
        data.socialSpy.put(id, true);
        data.ptime.put(id, 6000L);
        data.pweather.put(id, WeatherType.CLEAR);
        data.setPowerTool(id, Material.STICK, "help");

        Path lastSeenFile = dev.zellys.nexus.config.ModulePaths.resolveDataFile(tempDir, "toolkit", "lastseen.yml");
        listener.onPlayerQuit(new PlayerQuitEvent(player, Component.empty()));

        assertFalse(Files.exists(lastSeenFile), "lastseen.yml must not be written synchronously on quit thread");
        assertEquals(1, asyncQueue.size(), "lastseen.yml persistence must be queued on AsyncScheduler");
        asyncQueue.forEach(Runnable::run);
        assertTrue(Files.exists(lastSeenFile), "Running queued async save must persist lastseen.yml");

        assertFalse(data.backLocations.containsKey(id));
        assertFalse(data.lastMessager.containsKey(id));
        assertFalse(data.lastMessager.containsValue(id));
        assertFalse(data.rtoggle.containsKey(id));
        assertFalse(data.rtoggle.containsValue(id));
        assertFalse(data.afk.contains(id));
        assertFalse(data.unlimited.contains(id));
        assertFalse(data.socialSpy.containsKey(id));
        assertFalse(data.ptime.containsKey(id));
        assertFalse(data.pweather.containsKey(id));
        assertFalse(data.powertools.containsKey(id));
        assertFalse(data.powertoolsEnabled.contains(id));
    }

    @Test
    void joinStatsOffloadsSaveToAsyncSchedulerOnFirstJoin() {
        JoinModule.enable(plugin, null, new NexusConfig.JoinSettings());
        JoinService service = JoinModule.service();
        Path statsFile = dev.zellys.nexus.config.ModulePaths.resolveDataFile(tempDir, "join", "join-stats.yml");
        Player player = mockPlayer(UUID.randomUUID(), "Newcomer");

        service.handleJoin(player);

        assertFalse(Files.exists(statsFile), "join-stats.yml must not be written synchronously on join thread");
        assertEquals(1, asyncQueue.size(), "join-stats.yml persistence must be queued on AsyncScheduler");
        asyncQueue.forEach(Runnable::run);
        assertTrue(Files.exists(statsFile), "Running queued async save must persist join-stats.yml");
    }

    @Test
    void antibotPrunesExpiredIpWindows() throws Exception {
        AntibotService service = new AntibotService(new YamlStore(tempDir.resolve("antibot.yml")), -1L, 4);
        service.check("BotOne", "198.51.100.1");
        service.check("BotTwo", "198.51.100.2");

        Field joinsField = AntibotService.class.getDeclaredField("joins");
        joinsField.setAccessible(true);
        Map<?, ?> joins = (Map<?, ?>) joinsField.get(service);
        assertEquals(1, joins.size(), "Expired IP join windows must be evicted");
    }

    @Test
    void authSecurityPrunesExpiredAttempts() throws Exception {
        AuthSecurity security = new AuthSecurity(4, 64, 1, -1L);
        security.recordFailure(UUID.randomUUID(), "203.0.113.1");
        security.recordFailure(UUID.randomUUID(), "203.0.113.2");

        Field attemptsField = AuthSecurity.class.getDeclaredField("attempts");
        attemptsField.setAccessible(true);
        Map<?, ?> attempts = (Map<?, ?>) attemptsField.get(security);
        assertEquals(2, attempts.size(), "Expired lockout records from prior attempts must be evicted");
    }

    @Test
    void clanServicePrunesExpiredInvites() throws Exception {
        ClanService clans = new ClanService(new YamlStore(tempDir.resolve("clans.yml")), -1L, 16);
        UUID owner = UUID.randomUUID();
        clans.create(owner, "Alpha");
        clans.invite(owner, UUID.randomUUID());
        clans.invite(owner, UUID.randomUUID());

        Field invitesField = ClanService.class.getDeclaredField("invites");
        invitesField.setAccessible(true);
        Map<?, ?> invites = (Map<?, ?>) invitesField.get(clans);
        assertEquals(1, invites.size(), "Expired clan invites must be pruned");
    }

    @Test
    void serverControlCancelsCountdownWhenModuleManagerDisablesAll() throws Exception {
        dev.zellys.nexus.command.ZnRootCommand zn = new dev.zellys.nexus.command.ZnRootCommand(plugin, plugin.translator());
        setField(ZellysNexus.class, plugin, "znCommand", zn);
        org.bukkit.configuration.file.YamlConfiguration yaml = new org.bukkit.configuration.file.YamlConfiguration();
        yaml.set("modules.servercontrol.enabled", true);
        NexusConfig cfg = NexusConfig.load(tempDir.toFile(), yaml);
        setField(ZellysNexus.class, plugin, "config", cfg);

        dev.zellys.nexus.module.NexusModuleManager manager = new dev.zellys.nexus.module.NexusModuleManager(plugin);
        manager.enableWanted(cfg);
        Object wrapper = zn.modules().get("servercontrol").handler();
        Field outerHandler = wrapper.getClass().getDeclaredField("val$handler");
        outerHandler.setAccessible(true);
        Object handler = outerHandler.get(wrapper);
        Field serviceField = handler.getClass().getDeclaredField("service");
        serviceField.setAccessible(true);
        ServerControlService service = (ServerControlService) serviceField.get(handler);
        Player admin = mockPlayer(UUID.randomUUID(), "Admin");
        assertTrue(service.startCountdown(false, 30, "test", admin));
        assertTrue(service.isCountdownActive());

        manager.disableAll();
        assertFalse(service.isCountdownActive(), "Disabling ServerControl module must cancel active countdown");
    }

    private Player mockPlayer(UUID id, String name) {
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (p, m, args) -> switch (m.getName()) {
                    case "getUniqueId" -> id;
                    case "getName" -> name;
                    case "displayName" -> Component.text(name);
                    case "getWorld" -> world;
                    case "isOnline" -> true;
                    case "hasPlayedBefore" -> false;
                    case "hasPermission" -> true;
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
}
