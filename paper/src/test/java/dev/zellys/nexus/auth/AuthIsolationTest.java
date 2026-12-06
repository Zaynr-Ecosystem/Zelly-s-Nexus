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
package dev.zellys.nexus.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.join.JoinListener;
import dev.zellys.nexus.join.JoinService;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AuthIsolationTest {

    @TempDir
    Path tempDir;

    @Test
    void commandSendRemovesNonAuthCommandsUntilAuthenticated() throws Exception {
        AuthService service = new AuthService(new YamlStore(Files.createTempFile(tempDir, "auth", ".yml")));
        NexusConfig.AuthSettings settings = defaultAuthSettings();
        AuthListener listener = new AuthListener(
                null,
                service,
                PremiumVerifier.disabled(),
                FloodgateSupport.detect(null, null),
                settings,
                5L,
                Set.of());

        UUID id = UUID.randomUUID();
        Player player = proxyPlayer(id, "127.0.0.1");
        List<String> commands = new ArrayList<>(List.of("login", "register", "zn", "spawn", "warp", "tp", "gamemode"));
        PlayerCommandSendEvent event = new PlayerCommandSendEvent(player, commands);

        listener.onCommandSend(event);
        assertEquals(List.of("zn"), new ArrayList<>(event.getCommands()));

        assertEquals(AuthService.AuthResult.OK, service.register(id, "127.0.0.1", "secret123", "Tester"));
        List<String> afterLogin = new ArrayList<>(List.of("login", "zn", "spawn", "warp"));
        PlayerCommandSendEvent authedEvent = new PlayerCommandSendEvent(player, afterLogin);
        listener.onCommandSend(authedEvent);
        assertEquals(List.of("login", "zn", "spawn", "warp"), new ArrayList<>(authedEvent.getCommands()));
    }

    @Test
    void respawnHandlerRunsAtHighestPriority() throws NoSuchMethodException {
        Method onRespawn = AuthListener.class.getMethod("onRespawn", PlayerRespawnEvent.class);
        EventHandler handler = onRespawn.getAnnotation(EventHandler.class);
        assertEquals(EventPriority.HIGHEST, handler.priority());
    }

    @Test
    void joinAndQuitSuppressAnnouncementsWhileUnauthenticated() throws Exception {
        AuthService prevService = AuthModule.service();
        AuthWorldManager prevWm = AuthModule.worldManager();
        try {
            AuthService service = new AuthService(new YamlStore(Files.createTempFile(tempDir, "auth-join", ".yml")));
            AuthModule.setTestState(null, service, null);

            UUID id = UUID.randomUUID();
            Player player = proxyPlayer(id, "127.0.0.1");
            assertFalse(AuthModule.isPlayerAuthed(player));

            JoinListener joinListener = new JoinListener((JoinService) null);
            PlayerJoinEvent joinEvent = new PlayerJoinEvent(player, Component.text("joined"));
            joinListener.onJoin(joinEvent);
            assertNull(joinEvent.joinMessage());

            PlayerQuitEvent quitEvent = new PlayerQuitEvent(player, Component.text("left"), PlayerQuitEvent.QuitReason.DISCONNECTED);
            joinListener.onQuit(quitEvent);
            assertNull(quitEvent.quitMessage());

            assertEquals(AuthService.AuthResult.OK, service.register(id, "127.0.0.1", "secret123", "Tester"));
            assertTrue(AuthModule.isPlayerAuthed(player));
        } finally {
            AuthModule.setTestState(null, prevService, prevWm);
        }
    }

    @Test
    void authWorldNameAndTranslationKeysResolveCleanly() throws Exception {
        NexusConfig.AuthSettings settings = defaultAuthSettings();
        AuthWorldManager manager = new AuthWorldManager(settings, Files.createTempFile(tempDir, "auth-loc", ".yml"));
        assertEquals(settings.isolatedWorldName(), manager.worldName());
        assertTrue(manager.isAuthWorld(settings.isolatedWorldName()));
        assertFalse(manager.isAuthWorld("world"));

        Translator en = new Translator("en");
        Translator es = new Translator("es");
        String msgEn = en.get(TranslationKey.AUTH_TARGET_NOT_AUTHENTICATED, "Alex");
        String msgEs = es.get(TranslationKey.AUTH_TARGET_NOT_AUTHENTICATED, "Alex");
        assertTrue(msgEn.contains("Alex"));
        assertTrue(msgEs.contains("Alex"));
        assertFalse(msgEn.equals(TranslationKey.AUTH_TARGET_NOT_AUTHENTICATED.key()));
        assertFalse(msgEs.equals(TranslationKey.AUTH_TARGET_NOT_AUTHENTICATED.key()));
    }

    private static NexusConfig.AuthSettings defaultAuthSettings() {
        return new NexusConfig.AuthSettings(
                12,
                3,
                4,
                64,
                5,
                60L,
                20L,
                new NexusConfig.MojangSettings(java.time.Duration.ofSeconds(4), 3600L));
    }

    private static Player proxyPlayer(UUID id, String ip) throws Exception {
        InetSocketAddress address = new InetSocketAddress(InetAddress.getByName(ip), 25565);
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> id;
                    case "getAddress" -> address;
                    case "getName" -> "Tester";
                    case "equals" -> args != null && args.length == 1 && proxy == args[0];
                    case "hashCode" -> id.hashCode();
                    default -> null;
                });
    }
}
