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
package dev.zellys.nexus.trades;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** State machine, requests, logout and cancel reasons, settings and the trade log. */
class TradeStateTest {
    private static final long DELAY = 3_000L;
    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();
    private final UUID c = UUID.randomUUID();

    private TradeSession<String> readyBoth(long now) {
        TradeSession<String> s = new TradeSession<>(a, b, 0L);
        s.offer(a, 0, "diamond");
        assertTrue(s.ready(a, s.revision(), true, now));
        assertTrue(s.ready(b, s.revision(), true, now));
        return s;
    }

    @Test
    void confirmUnlocksOnlyAfterTheDelayAndNeedsBothPlayers() {
        TradeSession<String> s = readyBoth(1_000L);
        assertEquals(TradeSession.Confirm.WAIT, s.confirm(a, s.revision(), 3_999L, DELAY));
        assertEquals(TradeSession.Confirm.PENDING, s.confirm(a, s.revision(), 4_000L, DELAY));
        assertEquals(TradeSession.Confirm.PENDING, s.confirm(a, s.revision(), 4_001L, DELAY));
        assertEquals(TradeSession.Confirm.EXECUTE, s.confirm(b, s.revision(), 4_002L, DELAY));
    }

    @Test
    void confirmNeedsBothReady() {
        TradeSession<String> s = new TradeSession<>(a, b, 0L);
        s.ready(a, s.revision(), true, 0L);
        assertEquals(TradeSession.Confirm.NOT_READY, s.confirm(a, s.revision(), 99_000L, DELAY));
    }

    @Test
    void anyOfferChangeClearsBothReadyAndConfirmedMarks() {
        TradeSession<String> s = readyBoth(0L);
        s.confirm(a, s.revision(), DELAY, DELAY);
        s.offer(b, 2, "emerald");
        assertFalse(s.side(a).ready());
        assertFalse(s.side(b).ready());
        assertFalse(s.side(a).confirmed());

        s = readyBoth(0L);
        s.money(b, BigDecimal.TEN);
        assertFalse(s.bothReady());

        s = readyBoth(0L);
        s.offer(a, 0, null);
        assertFalse(s.bothReady());
        assertTrue(s.side(a).items().isEmpty());

        s = readyBoth(0L);
        s.clear(a);
        assertFalse(s.bothReady());
    }

    @Test
    void unchangedMoneyOrEmptyRemovalKeepsTheMarks() {
        TradeSession<String> s = readyBoth(0L);
        int revision = s.revision();
        s.money(a, new BigDecimal("0.00"));
        s.offer(b, 7, null);
        assertEquals(revision, s.revision());
        assertTrue(s.bothReady());
    }

    @Test
    void staleScreensCannotReadyOrConfirmAnOfferTheyNeverShowed() {
        TradeSession<String> s = new TradeSession<>(a, b, 0L);
        int seen = s.revision();
        s.offer(b, 0, "dirt");
        assertFalse(s.ready(a, seen, true, 0L));
        assertFalse(s.side(a).ready());

        s.ready(a, s.revision(), true, 0L);
        s.ready(b, s.revision(), true, 0L);
        assertEquals(TradeSession.Confirm.STALE, s.confirm(a, seen, DELAY, DELAY));
    }

    @Test
    void unreadyRestartsTheDelayAndDropsConfirmations() {
        TradeSession<String> s = readyBoth(0L);
        s.confirm(a, s.revision(), DELAY, DELAY);
        s.ready(b, s.revision(), false, DELAY);
        assertFalse(s.side(a).confirmed());
        s.ready(b, s.revision(), true, 10_000L);
        assertEquals(TradeSession.Confirm.WAIT, s.confirm(a, s.revision(), 12_000L, DELAY));
        assertEquals(1_000L, s.waitMillis(12_000L, DELAY));
    }

    @Test
    void reopenAfterARefusedSwapKeepsOffersButNeedsNewMarks() {
        TradeSession<String> s = readyBoth(0L);
        int revision = s.revision();
        s.reopen();
        assertFalse(s.bothReady());
        assertTrue(s.revision() > revision);
        assertEquals("diamond", s.side(a).items().get(0));
    }

    @Test
    void requestAcceptAndDeny() {
        TradeBook<String> book = new TradeBook<>();
        assertEquals(TradeBook.Sent.SELF, book.request(a, a, 0L, 0L, 1_000L));
        assertEquals(TradeBook.Sent.OK, book.request(a, b, 0L, 0L, 1_000L));
        assertEquals(TradeBook.Sent.BUSY, book.request(c, b, 10L, 0L, 1_000L));
        TradeSession<String> s = book.accept(b, 500L);
        assertNotNull(s);
        assertSame(s, book.session(a));
        assertSame(s, book.session(b));
        assertNull(book.pending(b, 500L));
        assertEquals(TradeBook.Sent.BUSY, book.request(c, a, 600L, 0L, 1_000L));
        assertEquals(TradeBook.Sent.BUSY, book.request(a, c, 600L, 0L, 1_000L));

        book.end(a);
        assertNull(book.session(b));
        book.request(a, b, 700L, 0L, 1_000L);
        assertNotNull(book.deny(b, 800L));
        assertNull(book.accept(b, 800L));
    }

    @Test
    void requestsExpireAndTheSenderHasACooldown() {
        TradeBook<String> book = new TradeBook<>();
        assertEquals(TradeBook.Sent.OK, book.request(a, b, 0L, 10_000L, 1_000L));
        assertEquals(TradeBook.Sent.COOLDOWN, book.request(a, c, 5_000L, 10_000L, 1_000L));
        assertEquals(5_000L, book.cooldownLeft(a, 5_000L, 10_000L));
        assertNull(book.accept(b, 1_000L));
        assertEquals(List.of(), book.expire(500L));

        book.request(a, b, 20_000L, 10_000L, 1_000L);
        List<TradeBook.Request> expired = book.expire(21_000L);
        assertEquals(1, expired.size());
        assertEquals(a, expired.get(0).from());
        assertNull(book.pending(b, 20_500L));
    }

    @Test
    void logoutEndsTheTradeAndDropsRequestsInBothDirections() {
        TradeBook<String> book = new TradeBook<>();
        book.request(a, b, 0L, 0L, 60_000L);
        TradeSession<String> s = book.accept(b, 1L);
        assertSame(s, book.leave(b));
        assertNull(book.session(a));
        assertNull(book.session(b));
        assertNull(book.leave(b));

        book.request(a, c, 2L, 0L, 60_000L);
        book.leave(a);
        assertNull(book.pending(c, 3L));

        book.request(b, c, 4L, 0L, 60_000L);
        book.leave(c);
        assertNull(book.pending(c, 5L));
    }

    @Test
    void interruptionsMapToTheirCancelReason() {
        TradeSettings s = TradeSettings.defaults();
        assertNull(s.interruption("world", "world", 10.0, 119_999L));
        assertEquals(TradeSession.Cancel.DISTANCE, s.interruption("world", "world", 10.01, 0L));
        assertEquals(TradeSession.Cancel.WORLD, s.interruption("world", "world_nether", 0.0, 0L));
        assertEquals(TradeSession.Cancel.TIMEOUT, s.interruption("world", "world", 0.0, 120_000L));
    }

    @Test
    void settingsLoadFromTheModuleFile(@TempDir Path dir) throws IOException {
        File file = dir.resolve("config.yml").toFile();
        Files.writeString(file.toPath(), """
            max_distance: 0
            timeout_seconds: 1
            confirm_delay_seconds: -4
            allow_money: false
            blocked_items: [bedrock, " Barrier "]
            worlds: [world]
            """);
        TradeSettings s = TradeSettings.load(file);
        assertNull(s.interruption("world", "world", 5_000.0, 0L));
        assertEquals(10, s.timeoutSeconds());
        assertEquals(0, s.confirmDelaySeconds());
        assertFalse(s.allowMoney());
        assertTrue(s.blocked("BEDROCK"));
        assertTrue(s.blocked("barrier"));
        assertFalse(s.blocked("DIRT"));
        assertTrue(s.worldAllowed("World"));
        assertFalse(s.worldAllowed("lobby"));
        assertEquals(TradeSession.Cancel.WORLD, s.interruption("lobby", "lobby", 0.0, 0L));
        assertTrue(TradeSettings.defaults().worldAllowed("anything"));
    }

    @Test
    void shippedConfigIsOnByDefaultAndMatchesTheDefaults() {
        File file = new File("src/main/resources/modules/trades/config.yml");
        org.bukkit.configuration.file.YamlConfiguration yaml =
                org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file);
        assertTrue(yaml.getBoolean("enabled", false));
        assertEquals(TradeSettings.defaults(), TradeSettings.load(file));
        assertTrue(dev.zellys.nexus.config.NexusConfig.MODULE_IDS.contains("trades"));
        assertFalse(dev.zellys.nexus.config.RecommendedService.RECOMMENDED_MODULES.contains("trades"));
    }

    @Test
    void everyOptionHasALabelInBothLanguages() {
        org.bukkit.configuration.file.YamlConfiguration yaml = org.bukkit.configuration.file.YamlConfiguration
                .loadConfiguration(new File("src/main/resources/modules/trades/config.yml"));
        for (String lang : List.of("en", "es")) {
            var translator = new dev.zellys.nexus.common.translation.Translator(lang);
            for (String key : yaml.getKeys(false)) {
                if (!key.equals("enabled")) {
                    assertTrue(translator.getRaw("cfg." + key) != null && !translator.getRaw("cfg." + key).equals("cfg." + key),
                            lang + " missing cfg." + key);
                }
            }
        }
    }

    @Test
    void logKeepsWhoItemsMoneyAndTime(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("logs").resolve("trades.log");
        assertEquals(List.of(), TradeLog.tail(file, 5));
        String line = TradeLog.line(java.time.LocalDateTime.of(2026, 11, 28, 10, 30, 5),
                new TradeLog.Party("Alice", a, List.of("DIAMOND x3", "STICK x1"), "5.00 Coins"),
                new TradeLog.Party("Bob", b, List.of(), ""));
        assertEquals("[2026-11-28 10:30:05] Alice (" + a + ") gave [DIAMOND x3, STICK x1] + 5.00 Coins"
                + " | Bob (" + b + ") gave []", line);
        TradeLog.append(file, line);
        TradeLog.append(file, "second\nforged");
        assertEquals(List.of("second forged"), TradeLog.tail(file, 1));
        assertEquals(2, TradeLog.tail(file, 10).size());
    }

    @Test
    void translatableItemNamesReadAsTextInPlainRenderers() {
        Component name = TradeText.name("item.minecraft.diamond_sword", "DIAMOND_SWORD", null);
        assertEquals("Diamond Sword", PlainTextComponentSerializer.plainText().serialize(name));
        Component named = TradeText.name("item.minecraft.stick", "STICK", Component.text("Wand"));
        assertEquals("Wand", PlainTextComponentSerializer.plainText().serialize(named));
    }
}
