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
package dev.zellys.nexus.privacy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.auth.AuthService;
import dev.zellys.nexus.ban.BanAudit;
import dev.zellys.nexus.clans.ClanService;
import dev.zellys.nexus.common.store.YamlStore;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DataErasureTest {
    private static final UUID GONE = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID STAYS = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @TempDir
    Path dir;

    @Test
    void scrubRemovesOnlyTheErasedPlayer() throws IOException {
        Path data = dir.resolve("data");
        Path economy = data.resolve("economy/balances.yml");
        new YamlStore(economy).save(Map.of("accounts", Map.of(
                GONE.toString(), Map.of("balance", "5", "name", "Alex"),
                STAYS.toString(), Map.of("balance", "7", "name", "Alexa"))));
        Path joins = data.resolve("join/join-stats.yml");
        new YamlStore(joins).save(Map.of("unique-joins", List.of(GONE.toString(), STAYS.toString())));
        Path mail = data.resolve("toolkit/mail.yml");
        new YamlStore(mail).save(Map.of(STAYS.toString(), List.of("Alex: hi", "Alexa: hello")));
        Path snapshot = data.resolve("inventory/snapshots/" + GONE + ".yml");
        new YamlStore(snapshot).save(Map.of("x", 1));
        Path untouched = data.resolve("warps/warps.yml");
        Files.createDirectories(untouched.getParent());
        Files.writeString(untouched, "# comment stays\nwarps:\n  alex:\n    world: world\n");

        assertEquals(Set.of(GONE), DataScrubber.idsByName(data, "alex"));
        DataScrubber.Result result = DataScrubber.scrub(List.of(data), Set.of(GONE), Set.of("Alex"));

        assertEquals(3, result.filesChanged());
        assertEquals(1, result.filesDeleted());
        assertTrue(result.failures().isEmpty());
        assertFalse(Files.exists(snapshot));
        assertFalse(Files.readString(economy).contains(GONE.toString()));
        assertTrue(Files.readString(economy).contains(STAYS.toString()));
        assertEquals(List.of(STAYS.toString()), new YamlStore(joins).load().get("unique-joins"));
        assertEquals(List.of("Alexa: hello"), new YamlStore(mail).load().get(STAYS.toString()));
        assertTrue(Files.readString(untouched).startsWith("# comment stays"));
    }

    @Test
    void scrubReachesTheCopiesAMigrationLeftBehind() throws IOException {
        Path legacy = dir.resolve("modules/travel/toolkit/mail.yml.migrated");
        new YamlStore(legacy).save(Map.of(GONE.toString(), List.of("x"), STAYS.toString(), List.of("Alex: hi", "ok")));
        Files.writeString(dir.resolve("config.yml"), "owner: " + GONE);

        assertEquals(List.of(legacy), DataScrubber.migratedCopies(dir));
        DataScrubber.scrub(DataScrubber.migratedCopies(dir), Set.of(GONE), Set.of("Alex"));

        assertEquals(Map.of(STAYS.toString(), List.of("ok")), new YamlStore(legacy).load());
    }

    @Test
    void logsLoseNamesAndAddressesButKeepOtherPlayers() throws IOException {
        Path logs = dir.resolve("logs");
        Files.createDirectories(logs);
        Path today = logs.resolve("nexus-" + LocalDate.now() + ".log");
        Files.writeString(today, "[12:00:00] INFO Alex traded with Alexa from 10.0.0.1.\n[12:00:01] INFO 10.0.0.12 pinged\n");

        assertEquals(1, DataScrubber.redactLogs(logs, List.of("Alex", "10.0.0.1")).linesRedacted());
        assertEquals(List.of("[12:00:00] INFO [erased] traded with Alexa from [erased].", "[12:00:01] INFO 10.0.0.12 pinged"),
                Files.readAllLines(today));

        Path old = logs.resolve("nexus-2020-01-01.log");
        Files.writeString(old, "[12:00:00] INFO login from 10.0.0.7: ok\n");
        assertEquals(1, DataScrubber.redactOldIps(logs, LocalDate.now().minusDays(90)));
        assertEquals(List.of("[12:00:00] INFO login from [erased]: ok"), Files.readAllLines(old));
        assertTrue(Files.readString(today).contains("10.0.0.12"));
    }

    @Test
    void authForgetsTheAccountAndPurgesOldAddresses() {
        YamlStore store = new YamlStore(dir.resolve("auth.yml"));
        long old = Instant.now().minusSeconds(200L * 86400).getEpochSecond();
        Map<String, Object> users = new LinkedHashMap<>();
        users.put(GONE.toString(), Map.of("ip", "10.0.0.1", "seen", old,
                "logs", List.of("2020-01-01T00:00:00Z | 10.0.0.2 | login_success")));
        users.put(STAYS.toString(), Map.of("ip", "10.0.0.3", "seen", old,
                "logs", List.of("2020-01-01T00:00:00Z | actor:Alex | mode_change",
                        "2020-01-01T00:00:00Z | 10.0.0.3 | login_success",
                        Instant.now() + " | 10.0.0.4 | login_success")));
        store.save(Map.of("users", users));
        AuthService service = new AuthService(store);

        assertEquals(Set.of("10.0.0.1", "10.0.0.2"), service.knownIps(Set.of(GONE)));
        service.forget(Set.of(GONE), Set.of("Alex"));
        assertFalse(service.hasAccount(GONE));
        assertTrue(service.getLogs(STAYS).get(0).contains("actor:[erased]"));

        assertEquals(2, service.purgeIps(Instant.now().minusSeconds(90L * 86400).getEpochSecond()));
        assertTrue(service.knownIps(Set.of(STAYS)).equals(Set.of("10.0.0.4")));
        assertTrue(service.getLogs(STAYS).get(1).endsWith(" | - | login_success"));
    }

    @Test
    void clanOwnershipPassesOnAndAnEmptyClanGoes() {
        ClanService service = new ClanService(new YamlStore(dir.resolve("clans.yml")));
        service.create(GONE, "alpha");
        service.invite(GONE, STAYS);
        service.accept(STAYS);

        service.forget(Set.of(GONE), Set.of("Alex"));
        assertEquals(STAYS.toString(), service.clanOf(STAYS).owner);
        assertEquals(null, service.clanOf(GONE));

        service.forget(Set.of(STAYS), Set.of("Alexa"));
        assertTrue(service.listClans().isEmpty());
    }

    @Test
    void banHistoryKeepsActiveBansAndPurgesOldAddresses() {
        BanAudit audit = new BanAudit(dir.resolve("ban-audit.yml"));
        Date old = new Date(0L);
        audit.record("ban", "Alex", "r", "Staff", old, null);
        audit.record("kick", "Bob", "r", "Alex", old, null);
        audit.record("banip", "10.0.0.1", "r", "Staff", old, null);
        audit.record("tempbanip", "10.0.0.2", "r", "Staff", old, null);

        audit.forget(Set.of("Alex"), Set.of("Alex"), target -> false);
        assertEquals(3, audit.records().size());
        assertEquals(DataScrubber.REDACTED, audit.records().get(0).get("staff"));

        assertEquals(1, audit.purgeIps(System.currentTimeMillis(), "10.0.0.1"::equals));
        assertEquals("10.0.0.1", audit.records().get(1).get("target"));
        assertEquals(DataScrubber.REDACTED, audit.records().get(2).get("target"));

        audit.forget(Set.of("10.0.0.1"), Set.of(), "10.0.0.1"::equals);
        assertEquals(3, audit.records().size());
    }
}
