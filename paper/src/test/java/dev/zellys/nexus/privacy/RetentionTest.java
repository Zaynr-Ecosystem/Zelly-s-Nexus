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
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RetentionTest {
    @TempDir
    Path dir;

    @Test
    void filesAreDeletedOnlyPastTheirLimit() throws IOException {
        LocalDate today = LocalDate.of(2026, 12, 3);
        Files.writeString(dir.resolve("pii-audit-2026-01-01.log"), "x");
        Files.writeString(dir.resolve("pii-audit-2026-12-01.log"), "x");
        Files.writeString(dir.resolve("pii-audit-notadate.log"), "x");
        Files.writeString(dir.resolve("other-2020-01-01.log"), "x");
        assertEquals(1, Retention.pruneFiles(dir, "pii-audit-", ".log", 30, today));
        assertFalse(Files.exists(dir.resolve("pii-audit-2026-01-01.log")));
        assertTrue(Files.exists(dir.resolve("pii-audit-2026-12-01.log")));
        assertTrue(Files.exists(dir.resolve("pii-audit-notadate.log")), "a name without a date is never touched");
        assertTrue(Files.exists(dir.resolve("other-2020-01-01.log")), "another prefix is never touched");
    }

    @Test
    void zeroKeepsEverythingAndAMissingFolderIsFine() throws IOException {
        Files.writeString(dir.resolve("nexus-2020-01-01.log"), "x");
        assertEquals(0, Retention.pruneFiles(dir, "nexus-", ".log", 0, LocalDate.now()));
        assertTrue(Files.exists(dir.resolve("nexus-2020-01-01.log")));
        assertEquals(0, Retention.pruneFiles(dir.resolve("missing"), "nexus-", ".log", 5, LocalDate.now()));
    }

    @Test
    void loginHistoryLinesPastTheLimitAreRemoved() {
        UUID id = UUID.randomUUID();
        YamlStore store = new YamlStore(dir.resolve("auth.yml"));
        Map<String, Object> users = new LinkedHashMap<>();
        users.put(id.toString(), Map.of("seen", 1L, "logs", List.of(
                "2020-01-01T00:00:00Z | 10.0.0.2 | login_success",
                Instant.now() + " | 10.0.0.2 | login_success")));
        store.save(Map.of("users", users));
        AuthService service = new AuthService(store);
        assertEquals(1, service.purgeLoginHistory(Instant.now().minusSeconds(90L * 86400).getEpochSecond()));
        assertEquals(1, service.getLogs(id).size());
        assertEquals(0, service.purgeLoginHistory(Instant.now().minusSeconds(90L * 86400).getEpochSecond()));
    }

    @Test
    void banHistoryKeepsBansInForceAndOpenEndedBans() {
        BanAudit audit = new BanAudit(dir.resolve("ban-audit.yml"), 50);
        long day = 86_400_000L;
        Date longAgo = new Date(System.currentTimeMillis() - 400 * day);
        Date ended = new Date(System.currentTimeMillis() - 300 * day);
        audit.record("kick", "Old", "r", "Staff", longAgo, null);
        audit.record("kick", "New", "r", "Staff", new Date(), null);
        audit.record("tempban", "Ended", "r", "Staff", longAgo, ended);
        audit.record("ban", "Forever", "r", "Staff", longAgo, null);
        audit.record("tempban", "Live", "r", "Staff", longAgo, ended);
        int removed = audit.purgeHistory(System.currentTimeMillis() - 90 * day, "Live"::equalsIgnoreCase);
        assertEquals(2, removed);
        List<String> left = audit.records().stream().map(r -> String.valueOf(r.get("target"))).toList();
        assertEquals(List.of("New", "Forever", "Live"), left);
    }
}
