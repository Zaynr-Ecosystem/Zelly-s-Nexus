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
package dev.zellys.nexus.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig.ChatSettings;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.Test;

class ChatModuleTest {

    @Test
    void testChatSetsAndQuitCleanup() {
        ChatSettings settings = new ChatSettings(100);
        ChatFormatter formatter = new ChatFormatter(settings);
        ChatModeration moderation = new ChatModeration(settings.moderation());
        Set<UUID> shoutEnabled = new HashSet<>();
        Set<UUID> chatHidden = new HashSet<>();
        Set<UUID> mentionsDisabled = new HashSet<>();
        AtomicBoolean chatMuted = new AtomicBoolean(false);

        ChatListener listener = new ChatListener(
                settings, formatter, moderation, shoutEnabled, chatHidden, mentionsDisabled, chatMuted, null
        );

        UUID id = UUID.randomUUID();
        Player player = mockPlayer(id, "Alice", "survival_world", new ArrayList<>());

        shoutEnabled.add(id);
        chatHidden.add(id);
        mentionsDisabled.add(id);
        formatter.snapshotPlayer(player);
        assertFalse(moderation.check(player, "Hello world").cancelled());
        assertTrue(moderation.check(player, "Hello world").cancelled());

        listener.onQuit(new PlayerQuitEvent(player, Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));

        assertFalse(shoutEnabled.contains(id));
        assertFalse(chatHidden.contains(id));
        assertFalse(mentionsDisabled.contains(id));
        assertFalse(moderation.check(player, "Hello world").cancelled());
    }

    @Test
    void testMentionsAndToggleCommandsAndFormatterCache() {
        ChatSettings settings = new ChatSettings(100);
        ChatFormatter formatter = new ChatFormatter(settings);
        Set<UUID> shoutEnabled = new HashSet<>();
        Set<UUID> chatHidden = new HashSet<>();
        Set<UUID> mentionsDisabled = new HashSet<>();
        AtomicBoolean chatMuted = new AtomicBoolean(false);
        Translator translator = new Translator("en");

        ChatSubcommand cmd = new ChatSubcommand(
                null, () -> translator, shoutEnabled, chatHidden, mentionsDisabled, chatMuted
        );

        UUID id = UUID.randomUUID();
        List<Component> messages = new ArrayList<>();
        Player player = mockPlayer(id, "Bob", "cached_world", messages);
        CommandSourceStack source = mockSource(player);

        cmd.execute(source, new String[] {"mentions", "off"});
        assertTrue(mentionsDisabled.contains(id));
        cmd.execute(source, new String[] {"mentions", "off"});
        assertTrue(mentionsDisabled.contains(id));
        cmd.execute(source, new String[] {"mentions", "on"});
        assertFalse(mentionsDisabled.contains(id));

        cmd.execute(source, new String[] {"toggle", "off"});
        assertTrue(chatHidden.contains(id));
        cmd.execute(source, new String[] {"toggle", "on"});
        assertFalse(chatHidden.contains(id));

        formatter.snapshotPlayer(player);
        Component formatted = formatter.format(player, Component.text("Bob"), Component.text("Hi there"), true, mentionsDisabled);
        String plain = PlainTextComponentSerializer.plainText().serialize(formatted);
        assertTrue(plain.contains("Bob"));
        assertTrue(plain.contains("Hi there"));
        assertEquals(5, messages.size());
    }

    @Test
    void testCustomShoutPermissionEnforcementAndTabCompletion() {
        ChatSettings base = new ChatSettings(100);
        ChatSettings customShout = new ChatSettings(
                base.enabled(),
                base.defaultChannel(),
                base.localRadius(),
                base.shoutPrefix(),
                "custom.chat.shout",
                base.defaultLocalFormat(),
                base.defaultGlobalFormat(),
                base.defaultPlayerHover(),
                base.defaultClickAction(),
                base.defaultClickValue(),
                base.groups(),
                base.placeholders(),
                base.mentions(),
                base.moderation(),
                base.announcements(),
                base.deathShowCoordinates()
        );
        Set<UUID> shoutEnabled = new HashSet<>();
        Set<UUID> chatHidden = new HashSet<>();
        Set<UUID> mentionsDisabled = new HashSet<>();
        AtomicBoolean chatMuted = new AtomicBoolean(false);
        Translator translator = new Translator("en");

        ChatSubcommand cmd = new ChatSubcommand(
                null, () -> translator, shoutEnabled, chatHidden, mentionsDisabled, chatMuted, customShout
        );

        UUID defaultPermId = UUID.randomUUID();
        Player defaultPermPlayer = mockPlayer(defaultPermId, "DefaultOnly", "world", new ArrayList<>(), Set.of("zn.chat.shout"));
        CommandSourceStack defaultSource = mockSource(defaultPermPlayer);

        Collection<String> defaultSuggestions = cmd.suggest(defaultSource, new String[] {""});
        assertFalse(defaultSuggestions.contains("shout"));
        assertTrue(cmd.suggest(defaultSource, new String[] {"shout", ""}).isEmpty());
        cmd.execute(defaultSource, new String[] {"shout", "on"});
        assertFalse(shoutEnabled.contains(defaultPermId));

        UUID customPermId = UUID.randomUUID();
        Player customPermPlayer = mockPlayer(customPermId, "CustomShouter", "world", new ArrayList<>(), Set.of("custom.chat.shout"));
        CommandSourceStack customSource = mockSource(customPermPlayer);

        Collection<String> customSuggestions = cmd.suggest(customSource, new String[] {""});
        assertTrue(customSuggestions.contains("shout"));
        Collection<String> shoutArgs = cmd.suggest(customSource, new String[] {"shout", ""});
        assertTrue(shoutArgs.contains("on"));
        assertTrue(shoutArgs.contains("off"));

        cmd.execute(customSource, new String[] {"shout", "on"});
        assertTrue(shoutEnabled.contains(customPermId));
        cmd.execute(customSource, new String[] {"shout", "off"});
        assertFalse(shoutEnabled.contains(customPermId));
    }

    private static Player mockPlayer(UUID id, String name, String worldName, List<Component> messages) {
        return mockPlayer(id, name, worldName, messages, Collections.emptySet());
    }

    private static Player mockPlayer(UUID id, String name, String worldName, List<Component> messages, Set<String> permissions) {
        World world = (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[] {World.class},
                (p, m, a) -> "getName".equals(m.getName()) ? worldName : null
        );
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[] {Player.class},
                (p, m, a) -> switch (m.getName()) {
                    case "getUniqueId" -> id;
                    case "getName" -> name;
                    case "getWorld" -> world;
                    case "getPing" -> 25;
                    case "hasPermission" -> a != null && a.length > 0 && permissions.contains(String.valueOf(a[0]));
                    case "sendMessage", "sendActionBar" -> {
                        if (a != null && a.length > 0 && a[0] instanceof Component c) {
                            messages.add(c);
                        }
                        yield null;
                    }
                    default -> m.getReturnType() == boolean.class ? false : (m.getReturnType() == int.class ? 0 : null);
                }
        );
    }

    private static CommandSourceStack mockSource(Player player) {
        return (CommandSourceStack) Proxy.newProxyInstance(
                CommandSourceStack.class.getClassLoader(),
                new Class<?>[] {CommandSourceStack.class},
                (p, m, a) -> "getSender".equals(m.getName()) ? player : null
        );
    }
}
