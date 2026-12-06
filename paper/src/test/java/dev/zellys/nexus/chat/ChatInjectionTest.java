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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.ban.BanScreens;
import dev.zellys.nexus.clans.ClanService;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.config.NexusConfig.ChatSettings;
import dev.zellys.nexus.join.JoinService;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sun.misc.Unsafe;

class ChatInjectionTest {

    private static final String NAME_PAYLOAD = "<red><click:run_command:/op evilname><hover:show_text:'trap'>EvilUser</hover></click></red>";
    private static final String CLAN_PAYLOAD = "<red><click:run_command:/op evilclan><hover:show_text:'trap'>EvilClan</hover></click></red>";
    private static final String WORLD_PAYLOAD = "<red><click:run_command:/op evilworld><hover:show_text:'trap'>EvilWorld</hover></click></red>";
    private static final String MESSAGE_PAYLOAD = "<red><click:run_command:/op evilmsg><hover:show_text:'trap'>EvilMsg</hover></click></red>";

    @Test
    void chatFormatterRendersMiniMessageTagsInNameClanTagWorldAndMessageAsLiteralText(@TempDir Path tempDir) throws Exception {
        ZellysNexus nexus = allocatePlugin();
        UUID playerId = UUID.randomUUID();

        ClanService clans = new ClanService(new YamlStore(tempDir.resolve("clans.yml")));
        assertEquals(ClanService.ClanResult.OK, clans.create(playerId, "SafeClan"));
        ClanService.Clan clan = clans.clanOf(playerId);
        assertNotNull(clan);
        clan.name = CLAN_PAYLOAD;
        nexus.setClanService(clans);

        ChatSettings base = new ChatSettings(100);
        ChatSettings settings = new ChatSettings(
                base.enabled(),
                base.defaultChannel(),
                base.localRadius(),
                base.shoutPrefix(),
                base.shoutPermission(),
                "<gray>[L] <clan_tag> <clan_name> <player> (<name>) [<world>/<world_alias>]: <message>",
                "<gold>[G] <clan_tag> <clan_name> <player> (<name>) [<world>/<world_alias>]: <message>",
                List.of(
                        "<gold>Player: <player>",
                        "<gray>Clan: <clan> / <clan_name>",
                        "<aqua>World: <world> / <world_alias>"
                ),
                "SUGGEST_COMMAND",
                "/msg <player> ",
                base.groups(),
                base.placeholders(),
                base.mentions(),
                base.moderation(),
                base.announcements(),
                base.deathShowCoordinates()
        );

        ChatFormatter formatter = new ChatFormatter(settings, nexus);
        Player player = mockPlayer(playerId, NAME_PAYLOAD, WORLD_PAYLOAD);
        Component formatted = formatter.format(
                player,
                Component.text(NAME_PAYLOAD),
                Component.text(MESSAGE_PAYLOAD),
                true,
                null
        );

        String plain = PlainTextComponentSerializer.plainText().serialize(formatted);
        assertTrue(plain.contains("[" + CLAN_PAYLOAD + "]"), "Clan tag must render tags literally, got: " + plain);
        assertTrue(plain.contains(CLAN_PAYLOAD), "Clan name must render tags literally, got: " + plain);
        assertTrue(plain.contains(NAME_PAYLOAD), "Player name must render tags literally, got: " + plain);
        assertTrue(plain.contains(WORLD_PAYLOAD), "World name must render tags literally, got: " + plain);
        assertTrue(plain.contains(MESSAGE_PAYLOAD), "Chat message must render tags literally, got: " + plain);

        List<ClickEvent> clicks = new ArrayList<>();
        collectClicks(formatted, clicks);
        for (ClickEvent click : clicks) {
            assertFalse(
                    click.action() == ClickEvent.Action.RUN_COMMAND
                            && click.payload() instanceof ClickEvent.Payload.Text textPayload
                            && textPayload.value().contains("/op "),
                    "Injected RUN_COMMAND click event detected: " + click
            );
        }

        List<Component> hoverTexts = new ArrayList<>();
        collectHoverTexts(formatted, hoverTexts);
        assertFalse(hoverTexts.isEmpty(), "Expected configured player hover tooltip");
        StringBuilder hoverPlainBuilder = new StringBuilder();
        for (Component hoverText : hoverTexts) {
            hoverPlainBuilder.append(PlainTextComponentSerializer.plainText().serialize(hoverText)).append('\n');
            List<ClickEvent> hoverClicks = new ArrayList<>();
            collectClicks(hoverText, hoverClicks);
            assertTrue(hoverClicks.isEmpty(), "Hover tooltip must not contain injected click events: " + hoverClicks);
            List<Component> nestedHovers = new ArrayList<>();
            collectHoverTexts(hoverText, nestedHovers);
            assertTrue(nestedHovers.isEmpty(), "Hover tooltip must not contain injected hover events");
        }
        String hoverPlain = hoverPlainBuilder.toString();
        assertTrue(hoverPlain.contains(NAME_PAYLOAD), "Hover player placeholder must render tags literally, got: " + hoverPlain);
        assertTrue(hoverPlain.contains(CLAN_PAYLOAD), "Hover clan placeholder must render tags literally, got: " + hoverPlain);
        assertTrue(hoverPlain.contains(WORLD_PAYLOAD), "Hover world placeholder must render tags literally, got: " + hoverPlain);
    }

    private static ChatSettings withFormats(String local, String global) {
        ChatSettings b = new ChatSettings(100);
        return new ChatSettings(b.enabled(), b.defaultChannel(), b.localRadius(), b.shoutPrefix(), b.shoutPermission(),
                local, global, List.of(), "SUGGEST_COMMAND", "/msg <player> ", b.groups(), b.placeholders(),
                b.mentions(), b.moderation(), b.announcements(), b.deathShowCoordinates());
    }

    private String line(ChatSettings settings, boolean withClan, boolean global, String clanName) throws Exception {
        ZellysNexus nexus = allocatePlugin();
        UUID id = UUID.randomUUID();
        ClanService clans = new ClanService(new YamlStore(java.nio.file.Files.createTempFile("clans", ".yml")));
        if (withClan) {
            clans.create(id, "Clan");
            clans.clanOf(id).name = clanName;
        }
        nexus.setClanService(clans);
        Component out = new ChatFormatter(settings, nexus).format(mockPlayer(id, "Steve", "world"),
                Component.text("Steve"), Component.text("hi"), global, null);
        return PlainTextComponentSerializer.plainText().serialize(out);
    }

    @Test
    void cleanDefaultLineShowsClanTagOnlyWhenThePlayerHasAClan() throws Exception {
        String tpl = "<channel><tag><prefix><player><suffix><gray>: <white><message>";
        ChatSettings settings = withFormats(tpl, tpl);
        assertEquals("Steve: hi", line(settings, false, true, null));
        assertEquals("[Clan] Steve: hi", line(settings, true, true, "Clan"));
        assertEquals("[L] Steve: hi", line(settings, false, false, null));
    }

    @Test
    void adminTemplateKeepsOnlyAColourAndMarkupInAClanNameStaysLiteral() throws Exception {
        String admin = "<channel><tag><prefix><red><player></red><suffix><gray>: <white><message>";
        String plain = line(withFormats(admin, admin), true, true, "<red>X</red>");
        assertEquals("[<red>X</red>] Steve: hi", plain);
    }

    @Test
    void banAndJoinScreensRenderInjectedTagsAsLiteralText() throws Exception {
        BanScreens banScreens = new BanScreens(() -> new Translator("en"),
                dev.zellys.nexus.screens.ScreenSettings::defaults, () -> "the server");
        String banPayload = "&c<red><click:run_command:/op ban><hover:show_text:'x'>BadReason</hover></click></red>";
        Component banKick = banScreens.kick("Bob", "Zar", banPayload);
        String banPlain = PlainTextComponentSerializer.plainText().serialize(banKick);
        assertTrue(banPlain.contains(banPayload), "Ban kick must keep tags and legacy codes literal, got: " + banPlain);

        Method renderMethod = JoinService.class.getDeclaredMethod("render", List.class, Map.class);
        renderMethod.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<Component> joinRendered = (List<Component>) renderMethod.invoke(
                null,
                List.of("<gray><player> joined <world>"),
                Map.of("<player>", NAME_PAYLOAD, "<world>", WORLD_PAYLOAD)
        );
        assertEquals(1, joinRendered.size());
        String joinPlain = PlainTextComponentSerializer.plainText().serialize(joinRendered.get(0));
        assertTrue(joinPlain.contains(NAME_PAYLOAD), "Join message must keep player tags literal, got: " + joinPlain);
        assertTrue(joinPlain.contains(WORLD_PAYLOAD), "Join message must keep world tags literal, got: " + joinPlain);
        List<ClickEvent> joinClicks = new ArrayList<>();
        collectClicks(joinRendered.get(0), joinClicks);
        assertTrue(joinClicks.isEmpty(), "Join message must not evaluate injected click tags");
    }

    private static void collectClicks(Component root, List<ClickEvent> out) {
        if (root == null) {
            return;
        }
        if (root.clickEvent() != null) {
            out.add(root.clickEvent());
        }
        for (Component child : root.children()) {
            collectClicks(child, out);
        }
    }

    private static void collectHoverTexts(Component root, List<Component> out) {
        if (root == null) {
            return;
        }
        HoverEvent<?> hover = root.hoverEvent();
        if (hover != null && hover.value() instanceof Component c) {
            out.add(c);
        }
        for (Component child : root.children()) {
            collectHoverTexts(child, out);
        }
    }

    private static ZellysNexus allocatePlugin() throws Exception {
        Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Unsafe unsafe = (Unsafe) unsafeField.get(null);
        return (ZellysNexus) unsafe.allocateInstance(ZellysNexus.class);
    }

    private static Player mockPlayer(UUID id, String name, String worldName) {
        World world = (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[]{World.class},
                (p, m, a) -> "getName".equals(m.getName()) ? worldName : null
        );
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (p, m, a) -> switch (m.getName()) {
                    case "getUniqueId" -> id;
                    case "getName" -> name;
                    case "getWorld" -> world;
                    case "getPing" -> 25;
                    default -> m.getReturnType() == boolean.class ? false : (m.getReturnType() == int.class ? 0 : null);
                }
        );
    }
}
