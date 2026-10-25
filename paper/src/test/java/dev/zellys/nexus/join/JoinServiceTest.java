/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.join;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.config.NexusConfig.JoinGroup;
import dev.zellys.nexus.text.TextFormat;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class JoinServiceTest {

    @Test
    void highestPriorityGroupWins() {
        JoinGroup low = new JoinGroup(0, "", List.of("low"));
        JoinGroup high = new JoinGroup(5, "", List.of("high"));
        assertEquals(high, JoinService.pick(List.of(low, high), node -> true));
    }

    @Test
    void permissionFiltersGroups() {
        JoinGroup vip = new JoinGroup(5, "zn.vip", List.of("vip"));
        JoinGroup plain = new JoinGroup(0, "", List.of("plain"));
        assertEquals(plain, JoinService.pick(List.of(vip, plain), node -> false));
        assertEquals(vip, JoinService.pick(List.of(vip, plain), node -> true));
    }

    @Test
    void tiesReturnOneOfTheTopGroups() {
        JoinGroup a = new JoinGroup(3, "", List.of("a"));
        JoinGroup b = new JoinGroup(3, "", List.of("b"));
        JoinGroup c = new JoinGroup(1, "", List.of("c"));
        JoinGroup picked = JoinService.pick(List.of(a, b, c), node -> true);
        assertTrue(picked == a || picked == b);
    }

    @Test
    void emptyGroupsPickNothing() {
        assertNull(JoinService.pick(List.<JoinGroup>of(), node -> true));
    }

    @Test
    void placeholdersAreFilledBeforeParsing() {
        String raw = "&a<player> joined &7from <world> (&f<online>&7/&f<uniquejoins>&7)";
        String filled = JoinService.fill(raw, Map.of(
                "<player>", "Bob",
                "<world>", "world",
                "<online>", "3",
                "<uniquejoins>", "42"));
        assertEquals("Bob joined from world (3/42)", PlainTextComponentSerializer.plainText().serialize(TextFormat.parse(filled)));
    }
}
