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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.chat.SignedMessage;
import net.kyori.adventure.text.Component;
import org.bukkit.Server;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

class AuthListenerTest {

    private static final SubcommandHandler NOOP = (source, args) -> {
    };

    @Test
    void znAuthRoutesAreOpenBeforeLoginAndRootAliasesAreBlocked() {
        Set<String> open = AuthListener.openCommands(Set.of());
        for (String znCmd : List.of("/zn", "/zn help", "/zn menu", "/zn auth login secret")) {
            assertTrue(AuthListener.allowedBeforeLogin(open, znCmd), znCmd);
        }
        for (String rootCmd : List.of("/auth", "/login secret", "/l secret", "/register secret", "/reg secret", "/zn a login secret", "/zn login secret", "/zn l secret", "/zn register secret", "/zn reg secret")) {
            assertFalse(AuthListener.allowedBeforeLogin(open, rootCmd), rootCmd);
        }
    }

    @Test
    void everythingElseStaysBlockedBeforeLogin() {
        Set<String> open = AuthListener.openCommands(Set.of("login", "l"));
        assertFalse(AuthListener.allowedBeforeLogin(open, "/register secret"));
        assertFalse(AuthListener.allowedBeforeLogin(open, "/spawn"));
        assertFalse(AuthListener.allowedBeforeLogin(open, "/zn antibot panic on"));
        assertFalse(AuthListener.allowedBeforeLogin(open, "/zn toolkit spawn"));
        assertFalse(AuthListener.allowedBeforeLogin(open, "/zn logout"));
        assertFalse(AuthListener.allowedBeforeLogin(open, "/loginx"));
    }

    @Test
    void allowedCommandsSupportsMultiWordAndCustomOverrides() {
        Set<String> open = AuthListener.openCommands(Set.of("auth"));
        List<String> allowed = List.of("/login", "/register", "/l", "/reg", "/zn toolkit motd", "rules");

        assertTrue(AuthListener.allowedBeforeLogin(open, "/zn help", allowed));
        assertTrue(AuthListener.allowedBeforeLogin(open, "/zn auth login secret", allowed));
        assertTrue(AuthListener.allowedBeforeLogin(open, "/zn toolkit motd", allowed));
        assertTrue(AuthListener.allowedBeforeLogin(open, "/zn   toolkit   motd extra", allowed));
        assertTrue(AuthListener.allowedBeforeLogin(open, "/rules", allowed));
        assertTrue(AuthListener.allowedBeforeLogin(open, "/login pw", allowed));

        assertFalse(AuthListener.allowedBeforeLogin(open, "/zn toolkit spawn", allowed));
        assertFalse(AuthListener.allowedBeforeLogin(open, "/zn toolkit motd2", allowed));
        assertFalse(AuthListener.allowedBeforeLogin(open, "/rules2", allowed));
        assertFalse(AuthListener.allowedBeforeLogin(open, "/loginx", allowed));
    }

    @Test
    void beforeLoginTabCompletionOffersOnlyTheStepLeft(@TempDir Path tempDir) throws Exception {
        NexusConfig.AuthSettings settings = authSettings(true, List.of("/zn auth"));
        PremiumVerifier verifier = new PremiumVerifier(tempDir.resolve("missing.yml"), false, false, null, msg -> {});
        AuthService service = new AuthService(new YamlStore(tempDir.resolve("auth-tab.yml")),
                new AuthSecurity(6, 64, 5, 60L), new MojangResolver(Duration.ofSeconds(4), 60L, 60L, false), verifier, settings);
        Translator en = new Translator("en");
        AuthSubcommand command = new AuthSubcommand(() -> en, service, null, null, verifier, null);
        InetSocketAddress address = new InetSocketAddress(InetAddress.getLoopbackAddress(), 25565);
        UUID id = UUID.randomUUID();
        Player player = mockPlayer(id, "Newcomer", address);
        io.papermc.paper.command.brigadier.CommandSourceStack source = (io.papermc.paper.command.brigadier.CommandSourceStack) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[] {io.papermc.paper.command.brigadier.CommandSourceStack.class},
                (proxy, method, args) -> "getSender".equals(method.getName()) ? player : null);

        assertEquals(List.of("register"), List.copyOf(command.suggest(source, new String[] {""})));
        assertEquals(List.of("<password>"), List.copyOf(command.suggest(source, new String[] {"register", ""})));
        service.register(id, "10.0.0.9", "Secret12", "Newcomer");
        service.logout(id);
        assertEquals(List.of("login", "recover"), List.copyOf(command.suggest(source, new String[] {""})));
    }

    @Test
    void muteChatAndAllowedCommandsEnforcedOnEvents(@TempDir Path tempDir) throws Exception {
        NexusConfig.AuthSettings mutedSettings = authSettings(true, List.of("/zn auth", "/zn help", "/zn toolkit motd"));
        AuthService service = new AuthService(
                new YamlStore(tempDir.resolve("auth.yml")),
                new AuthSecurity(6, 64, 5, 60L),
                new MojangResolver(Duration.ofSeconds(4), 60L, 60L, false),
                new PremiumVerifier(tempDir.resolve("missing.yml"), false, false, null, msg -> {}),
                mutedSettings);
        ZellysNexus plugin = allocatePlugin(new Translator("en"));
        AuthListener listener = new AuthListener(plugin, service,
                new PremiumVerifier(tempDir.resolve("missing.yml"), false, false, null, msg -> {}),
                FloodgateSupport.detect(null, msg -> {}),
                mutedSettings, 0L, Set.of("auth"));

        UUID playerId = UUID.randomUUID();
        InetSocketAddress addr = new InetSocketAddress(InetAddress.getLoopbackAddress(), 25565);
        Player unauthed = mockPlayer(playerId, "Unauthed", addr);
        SignedMessage signed = SignedMessage.system("hello", Component.text("hello"));

        AsyncChatEvent mutedChat = new AsyncChatEvent(true, unauthed, Set.of(), ChatRenderer.defaultRenderer(), Component.text("hello"), Component.text("hello"), signed);
        listener.onChat(mutedChat);
        assertTrue(mutedChat.isCancelled());

        PlayerCommandPreprocessEvent allowedMulti = new PlayerCommandPreprocessEvent(unauthed, "/zn toolkit motd");
        listener.onCommand(allowedMulti);
        assertFalse(allowedMulti.isCancelled());

        PlayerCommandPreprocessEvent allowedHelp = new PlayerCommandPreprocessEvent(unauthed, "/zn help");
        listener.onCommand(allowedHelp);
        assertFalse(allowedHelp.isCancelled());

        PlayerCommandPreprocessEvent blocked = new PlayerCommandPreprocessEvent(unauthed, "/zn toolkit spawn");
        listener.onCommand(blocked);
        assertTrue(blocked.isCancelled());

        listener.update(authSettings(false, List.of("/zn auth", "/zn help")));
        AsyncChatEvent unmutedChat = new AsyncChatEvent(true, unauthed, Set.of(), ChatRenderer.defaultRenderer(), Component.text("hello"), Component.text("hello"), signed);
        listener.onChat(unmutedChat);
        assertFalse(unmutedChat.isCancelled());

        service.register(playerId, addr.getAddress().getHostAddress(), "Secret12", "Unauthed");
        listener.update(mutedSettings);
        AsyncChatEvent authedChat = new AsyncChatEvent(true, unauthed, Set.of(), ChatRenderer.defaultRenderer(), Component.text("hello"), Component.text("hello"), signed);
        listener.onChat(authedChat);
        assertFalse(authedChat.isCancelled());
    }

    /** Folia cannot create the isolated world: with no world manager an unauthenticated player is held in place. */
    @Test
    void withoutAnIsolatedWorldAnUnauthenticatedPlayerIsHeldWhereTheyJoin(@TempDir Path tempDir) throws Exception {
        NexusConfig.AuthSettings settings = authSettings(true, List.of("/zn auth"));
        AuthService service = new AuthService(
                new YamlStore(tempDir.resolve("auth.yml")),
                new AuthSecurity(6, 64, 5, 60L),
                new MojangResolver(Duration.ofSeconds(4), 60L, 60L, false),
                new PremiumVerifier(tempDir.resolve("missing.yml"), false, false, null, msg -> {}),
                settings);
        ZellysNexus plugin = allocatePlugin(new Translator("en"));
        AuthListener listener = new AuthListener(plugin, service,
                new PremiumVerifier(tempDir.resolve("missing.yml"), false, false, null, msg -> {}),
                FloodgateSupport.detect(null, msg -> {}),
                settings, 0L, Set.of("auth"));
        Player unauthed = mockPlayer(UUID.randomUUID(), "Held", new InetSocketAddress(InetAddress.getLoopbackAddress(), 25565));

        org.bukkit.event.player.PlayerMoveEvent walk = new org.bukkit.event.player.PlayerMoveEvent(unauthed,
                new org.bukkit.Location(null, 0, 64, 0), new org.bukkit.Location(null, 3, 64, 0));
        listener.onMove(walk);
        assertTrue(walk.isCancelled(), "cannot walk away");

        org.bukkit.event.player.PlayerItemHeldEvent held = new org.bukkit.event.player.PlayerItemHeldEvent(unauthed, 0, 1);
        listener.onItemHeld(held);
        assertTrue(held.isCancelled(), "cannot change the held item");

        PlayerCommandPreprocessEvent command = new PlayerCommandPreprocessEvent(unauthed, "/spawn");
        listener.onCommand(command);
        assertTrue(command.isCancelled(), "other commands stay blocked");
    }

    @Test
    void shippedAuthConfigAllowsOnlyZnCommandsBeforeLogin(@TempDir Path tempDir) throws Exception {
        YamlConfiguration yaml;
        try (InputStream in = AuthListenerTest.class.getClassLoader().getResourceAsStream("modules/auth/config.yml")) {
            assertNotNull(in, "modules/auth/config.yml must exist");
            try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                yaml = YamlConfiguration.loadConfiguration(reader);
            }
        }
        List<String> shippedAllowed = yaml.getStringList("allowed-commands");
        NexusConfig.AuthSettings shippedSettings = authSettings(true, shippedAllowed);
        AuthService service = new AuthService(
                new YamlStore(tempDir.resolve("auth-shipped.yml")),
                new AuthSecurity(6, 64, 5, 60L),
                new MojangResolver(Duration.ofSeconds(4), 60L, 60L, false),
                new PremiumVerifier(tempDir.resolve("missing.yml"), false, false, null, msg -> {}),
                shippedSettings);
        ZellysNexus plugin = allocatePlugin(new Translator("en"));
        AuthListener listener = new AuthListener(plugin, service,
                new PremiumVerifier(tempDir.resolve("missing.yml"), false, false, null, msg -> {}),
                FloodgateSupport.detect(null, msg -> {}),
                shippedSettings, 0L, Set.of());

        Player unauthed = mockPlayer(UUID.randomUUID(), "Unauthed", new InetSocketAddress(InetAddress.getLoopbackAddress(), 25565));

        for (String blockedCmd : List.of("/login secret", "/register secret", "/l secret", "/reg secret", "/zn a login secret", "/zn login secret", "/zn register secret")) {
            PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(unauthed, blockedCmd);
            listener.onCommand(event);
            assertTrue(event.isCancelled(), blockedCmd + " must be blocked before login");
        }

        for (String allowedCmd : List.of("/zn auth login secret", "/zn help", "/zn menu")) {
            PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(unauthed, allowedCmd);
            listener.onCommand(event);
            assertFalse(event.isCancelled(), allowedCmd + " must be allowed before login");
        }
    }

    private static NexusConfig.AuthSettings authSettings(boolean muteChat, List<String> allowedCommands) {
        return new NexusConfig.AuthSettings(
                12,
                3,
                4,
                64,
                5,
                60L,
                20L,
                new NexusConfig.MojangSettings(Duration.ofSeconds(4), 3600L, 60L),
                new NexusConfig.PremiumSettings(false, false, NexusConfig.NameProtection.PASSWORD, true),
                false,
                true,
                false,
                true,
                true,
                0,
                false,
                false,
                true,
                muteChat,
                allowedCommands,
                false,
                "nexus_auth");
    }

    private static ZellysNexus allocatePlugin(Translator translator) throws Exception {
        Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Unsafe unsafe = (Unsafe) unsafeField.get(null);
        ZellysNexus plugin = (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);
        Field trField = ZellysNexus.class.getDeclaredField("translator");
        trField.setAccessible(true);
        trField.set(plugin, translator);
        return plugin;
    }

    private static Player mockPlayer(UUID uuid, String name, InetSocketAddress addr) {
        Server server = (Server) Proxy.newProxyInstance(
                Server.class.getClassLoader(),
                new Class<?>[]{Server.class},
                (proxy, method, args) -> method.getName().equals("getOnlinePlayers") ? List.of() : null);
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> uuid;
                    case "getName" -> name;
                    case "getAddress" -> addr;
                    case "getServer" -> server;
                    case "isOnline" -> true;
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
