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
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.toolkit.commands.PlayerCommands;
import dev.zellys.nexus.toolkit.commands.TeleportCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** /zn tpauto accepts requests by itself; /zn ignore blocks messages, mail, chat and requests, and persists. */
class ToolkitSocialTest {

    @TempDir
    Path dir;

    private Server previous;
    private ToolkitData data;
    private TeleportCommands teleport;
    private PlayerCommands players;
    private final Map<String, Player> online = new java.util.LinkedHashMap<>();
    private final Map<String, List<String>> inbox = new java.util.HashMap<>();
    private final List<String> teleported = new ArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        Server server = (Server) Proxy.newProxyInstance(Server.class.getClassLoader(), new Class<?>[] {Server.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getPlayerExact" -> online.get((String) args[0]);
                    case "getPlayer" -> online.values().stream()
                            .filter(p -> p.getUniqueId().equals(args[0])).findFirst().orElse(null);
                    case "getOnlinePlayers" -> online.values();
                    case "getOfflinePlayers" -> new org.bukkit.OfflinePlayer[0];
                    default -> null;
                });
        previous = swapServer(server);
        data = new ToolkitData(null, dir);
        Translator translator = new Translator("en");
        teleport = new TeleportCommands(null, data, translator);
        players = new PlayerCommands(null, data, translator);
        join("Ann");
        join("Bob");
        dev.zellys.nexus.text.Unthrottled.apply();
    }

    @AfterEach
    void tearDown() throws Exception {
        swapServer(previous);
    }

    @Test
    void tpautoAcceptsRequestsAndLeavesTptoggleAlone() {
        run(teleport, "Bob", "tpauto");
        run(teleport, "Ann", "tpa", "Bob");

        assertEquals(List.of("Ann"), teleported);
        assertTrue(data.tpaRequests.isEmpty());
        assertTrue(data.tpToggles.isEmpty(), "tpauto must not change tptoggle");
        assertSaw("Bob", "accepted automatically");

        teleported.clear();
        run(teleport, "Ann", "tpahere", "Bob");
        assertEquals(List.of("Bob"), teleported);

        teleported.clear();
        run(teleport, "Bob", "tpauto");
        run(teleport, "Ann", "tpa", "Bob");
        assertTrue(teleported.isEmpty(), "second /zn tpauto turns it off");
        assertEquals(1, data.tpaRequests.size());
    }

    @Test
    void ignoreBlocksMessagesRepliesMailAndRequests() {
        run(players, "Bob", "ignore", "Ann");
        inbox.get("Bob").clear();

        run(players, "Ann", "msg", "Bob", "psst-1");
        data.lastMessager.put(id("Ann"), id("Bob"));
        run(players, "Ann", "reply", "psst-2");
        run(players, "Ann", "mail", "send", "Bob", "psst-3");
        run(players, "Ann", "mail", "sendall", "psst-4");
        run(teleport, "Ann", "tpa", "Bob");
        run(teleport, "Ann", "tpahere", "Bob");

        assertTrue(inbox.get("Bob").isEmpty(), "Bob got: " + inbox.get("Bob"));
        assertFalse(data.mail.containsKey(id("Bob")));
        assertTrue(data.tpaRequests.isEmpty());
        assertSaw("Ann", "ignoring you");
    }

    @Test
    void ignoreHidesChatAndSurvivesARestart() {
        run(players, "Bob", "ignore", "Ann");

        Set<Audience> viewers = new LinkedHashSet<>(online.values());
        AsyncChatEvent event = new AsyncChatEvent(true, online.get("Ann"), viewers,
                io.papermc.paper.chat.ChatRenderer.defaultRenderer(), Component.text("hi"), Component.text("hi"), null);
        new ToolkitListener(null, data).onAsyncChat(event);
        assertEquals(Set.of(online.get("Ann")), event.viewers());

        ToolkitData reloaded = new ToolkitData(null, dir);
        assertTrue(reloaded.isIgnoring(id("Bob"), id("Ann")));
        assertFalse(reloaded.isIgnoring(id("Ann"), id("Bob")));

        reloaded.forget(Set.of(id("Ann")), Set.of("Ann"));
        assertFalse(new ToolkitData(null, dir).isIgnoring(id("Bob"), id("Ann")));
    }

    private UUID id(String name) {
        return online.get(name).getUniqueId();
    }

    private void assertSaw(String name, String text) {
        assertTrue(inbox.get(name).stream().anyMatch(line -> line.contains(text)), name + " saw " + inbox.get(name));
    }

    private void run(dev.zellys.nexus.toolkit.commands.DomainCommands domain, String name, String... args) {
        Player player = online.get(name);
        CommandSourceStack source = (CommandSourceStack) Proxy.newProxyInstance(CommandSourceStack.class.getClassLoader(),
                new Class<?>[] {CommandSourceStack.class},
                (proxy, method, a) -> "getSender".equals(method.getName()) || "getExecutor".equals(method.getName()) ? player : null);
        domain.execute(source, args);
    }

    private void join(String name) {
        UUID uuid = UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        List<String> lines = new ArrayList<>();
        inbox.put(name, lines);
        Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[] {Player.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getName": return name;
                        case "getUniqueId": return uuid;
                        case "hasPermission", "isOnline": return true;
                        case "getLocation": return new Location(null, 0, 64, 0);
                        case "teleportAsync":
                            teleported.add(name);
                            return CompletableFuture.completedFuture(true);
                        case "sendMessage", "sendActionBar":
                            if (args != null && args[0] instanceof Component c) {
                                lines.add(PlainTextComponentSerializer.plainText().serialize(c));
                            }
                            return null;
                        case "equals": return proxy == args[0];
                        case "hashCode": return uuid.hashCode();
                        case "toString": return name;
                        default:
                            Class<?> type = method.getReturnType();
                            if (type == boolean.class) return false;
                            if (type.isPrimitive() && type != void.class) return 0;
                            return null;
                    }
                });
        online.put(name, player);
    }

    private static Server swapServer(Server next) throws Exception {
        Field field = org.bukkit.Bukkit.class.getDeclaredField("server");
        field.setAccessible(true);
        Server before = (Server) field.get(null);
        field.set(null, next);
        return before;
    }
}
