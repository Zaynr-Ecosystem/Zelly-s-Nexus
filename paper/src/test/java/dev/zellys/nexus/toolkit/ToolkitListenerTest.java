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
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import net.kyori.adventure.text.Component;
import org.bukkit.damage.DamageSource;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

class ToolkitListenerTest {

    @Test
    void firstJoinSpawnFollowsConfigFlag(@TempDir Path tempDir) throws Exception {
        World world = mockWorld("world");
        Location spawnLoc = new Location(world, 100.5, 70.0, -50.5);
        Location initialLoc = new Location(world, 0.5, 64.0, 0.5);

        AtomicReference<Location> currentLoc = new AtomicReference<>(initialLoc);
        Player newPlayer = mockPlayer(UUID.randomUUID(), "FirstJoin", false, currentLoc);
        ToolkitData dataEnabled = new ToolkitData(null, tempDir.resolve("enabled"));
        dataEnabled.spawnData.put("world", spawnLoc);

        ToolkitListener listenerEnabled = new ToolkitListener(
                pluginWithToolkitSettings(true, false, true), dataEnabled);
        listenerEnabled.onPlayerJoin(new PlayerJoinEvent(newPlayer, Component.empty()));
        assertEquals(spawnLoc, currentLoc.get());

        currentLoc.set(initialLoc);
        ToolkitData dataDisabled = new ToolkitData(null, tempDir.resolve("disabled"));
        dataDisabled.spawnData.put("world", spawnLoc);
        ToolkitListener listenerDisabled = new ToolkitListener(
                pluginWithToolkitSettings(false, false, true), dataDisabled);
        listenerDisabled.onPlayerJoin(new PlayerJoinEvent(newPlayer, Component.empty()));
        assertEquals(initialLoc, currentLoc.get());

        Player returningPlayer = mockPlayer(UUID.randomUUID(), "Returning", true, currentLoc);
        listenerEnabled.onPlayerJoin(new PlayerJoinEvent(returningPlayer, Component.empty()));
        assertEquals(initialLoc, currentLoc.get());
    }

    @Test
    void respawnAtSpawnFollowsConfigFlag(@TempDir Path tempDir) throws Exception {
        World world = mockWorld("world");
        Location spawnLoc = new Location(world, 10.5, 80.0, 20.5);
        Location bedLoc = new Location(world, 200.5, 65.0, 300.5);
        Player player = mockPlayer(UUID.randomUUID(), "Respawner", true, new AtomicReference<>(bedLoc));

        ToolkitData data = new ToolkitData(null, tempDir.resolve("respawn"));
        data.spawnData.put("world", spawnLoc);

        ToolkitListener spawnOnDeathTrue = new ToolkitListener(
                pluginWithToolkitSettings(true, true, true), data);
        PlayerRespawnEvent eventTrue = new PlayerRespawnEvent(player, bedLoc, false, false, false, PlayerRespawnEvent.RespawnReason.DEATH);
        spawnOnDeathTrue.onPlayerRespawn(eventTrue);
        assertEquals(spawnLoc, eventTrue.getRespawnLocation());

        ToolkitListener spawnOnDeathFalse = new ToolkitListener(
                pluginWithToolkitSettings(true, false, true), data);
        PlayerRespawnEvent eventFalse = new PlayerRespawnEvent(player, bedLoc, false, false, false, PlayerRespawnEvent.RespawnReason.DEATH);
        spawnOnDeathFalse.onPlayerRespawn(eventFalse);
        assertEquals(bedLoc, eventFalse.getRespawnLocation());
    }

    @Test
    void deathBackSaveFollowsConfigFlag(@TempDir Path tempDir) throws Exception {
        World world = mockWorld("world");
        Location deathLoc = new Location(world, 42.0, 68.0, -99.0);
        UUID playerId = UUID.randomUUID();
        Player player = mockPlayer(playerId, "DyingPlayer", true, new AtomicReference<>(deathLoc));
        DamageSource source = mockDamageSource();

        ToolkitData savedData = new ToolkitData(null, tempDir.resolve("save"));
        ToolkitListener saveListener = new ToolkitListener(
                pluginWithToolkitSettings(true, false, true), savedData);
        saveListener.onPlayerDeath(new PlayerDeathEvent(player, source, List.of(), 0, ""));
        assertEquals(deathLoc, savedData.backLocations.get(playerId));

        ToolkitData skippedData = new ToolkitData(null, tempDir.resolve("skip"));
        ToolkitListener skipListener = new ToolkitListener(
                pluginWithToolkitSettings(true, false, false), skippedData);
        skipListener.onPlayerDeath(new PlayerDeathEvent(player, source, List.of(), 0, ""));
        assertNull(skippedData.backLocations.get(playerId));
    }

    @Test
    void setTprRangeWritesNestedRtpPathAndReloads(@TempDir Path tempDir) throws Exception {
        Path toolkitDir = dev.zellys.nexus.config.ModuleLayout.moduleDir(tempDir, "toolkit");
        Files.createDirectories(toolkitDir);
        Files.writeString(toolkitDir.resolve("config.yml"), """
                toolkit:
                  rtp:
                    rtp-min: -1000
                    rtp-max: 1000
                """);

        ZellysNexus plugin = allocatePlugin(tempDir, toolkitSettings(true, false, true));
        ToolkitData data = new ToolkitData(plugin, tempDir);
        data.setTprRange(-450, 900);

        NexusConfig reloaded = NexusConfig.load(tempDir.toFile(), new org.bukkit.configuration.file.YamlConfiguration());
        assertEquals(-450, reloaded.toolkit().rtpMin());
        assertEquals(900, reloaded.toolkit().rtpMax());
    }

    private static NexusConfig.ToolkitSettings toolkitSettings(
            boolean spawnOnFirstJoin, boolean spawnOnDeath, boolean backSaveOnDeath) {
        return new NexusConfig.ToolkitSettings(
                100, 100, -1000, 1000, 120L,
                3, true, true,
                spawnOnFirstJoin, spawnOnDeath,
                10, backSaveOnDeath, 60);
    }

    private static ZellysNexus pluginWithToolkitSettings(
            boolean spawnOnFirstJoin, boolean spawnOnDeath, boolean backSaveOnDeath) throws Exception {
        return allocatePlugin(Files.createTempDirectory("toolkit-listener"),
                toolkitSettings(spawnOnFirstJoin, spawnOnDeath, backSaveOnDeath));
    }

    private static ZellysNexus allocatePlugin(Path dataDir, NexusConfig.ToolkitSettings settings) throws Exception {
        Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Unsafe unsafe = (Unsafe) unsafeField.get(null);

        ZellysNexus plugin = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);
        Field trField = ZellysNexus.class.getDeclaredField("translator");
        trField.setAccessible(true);
        trField.set(plugin, new Translator("en"));

        NexusConfig cfg = new NexusConfig(
                0, "en", true, true, false, false, false, false,
                Map.of("toolkit", true),
                null, null, settings, null, null, null, null, null, null, null, null, null);
        Field cfgField = ZellysNexus.class.getDeclaredField("config");
        cfgField.setAccessible(true);
        cfgField.set(plugin, cfg);

        Field dataField = org.bukkit.plugin.java.JavaPlugin.class.getDeclaredField("dataFolder");
        dataField.setAccessible(true);
        dataField.set(plugin, dataDir.toFile());
        return plugin;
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

    private static Player mockPlayer(UUID uuid, String name, boolean playedBefore, AtomicReference<Location> location) {
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> uuid;
                    case "getName" -> name;
                    case "hasPlayedBefore" -> playedBefore;
                    case "getLocation" -> location.get();
                    case "getWorld" -> location.get().getWorld();
                    case "isOnline" -> true;
                    case "teleportAsync" -> {
                        if (args != null && args.length > 0 && args[0] instanceof Location loc) {
                            location.set(loc);
                        }
                        yield CompletableFuture.completedFuture(true);
                    }
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> uuid.hashCode();
                    case "toString" -> "MockPlayer[" + name + "]";
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static DamageSource mockDamageSource() {
        return (DamageSource) Proxy.newProxyInstance(
                DamageSource.class.getClassLoader(),
                new Class<?>[]{DamageSource.class},
                (proxy, method, args) -> defaultValue(method.getReturnType()));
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
