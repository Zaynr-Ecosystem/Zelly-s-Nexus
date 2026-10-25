/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.ban;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BanAuditTest {

    @TempDir
    Path dir;

    @Test
    void recordsAppendAndSurviveReload() {
        Path file = dir.resolve("ban-audit.yml");
        BanAudit audit = new BanAudit(file, 10);
        audit.record("tempban", "Bob", "griefing", "Zar", new Date(1000L), new Date(2000L));

        BanAudit reloaded = new BanAudit(file, 10);
        List<Map<String, Object>> records = reloaded.records();
        assertEquals(1, records.size());
        assertEquals("tempban", records.get(0).get("kind"));
        assertEquals("Bob", records.get(0).get("target"));
        assertEquals("griefing", records.get(0).get("reason"));
        assertEquals("Zar", records.get(0).get("staff"));
        assertEquals(1000L, ((Number) records.get(0).get("created-at")).longValue());
        assertEquals(2000L, ((Number) records.get(0).get("expires-at")).longValue());
    }

    @Test
    void revocationAppendsItsOwnRecord() {
        BanAudit audit = new BanAudit(dir.resolve("ban-audit.yml"), 10);
        audit.record("suspend", "Bob", "griefing", "Zar", new Date(1000L), new Date(2000L));
        audit.record("unsuspend", "Bob", "", "Zar", new Date(3000L), null);

        List<Map<String, Object>> records = audit.records();
        assertEquals(2, records.size());
        assertEquals("suspend", records.get(0).get("kind"));
        assertEquals("unsuspend", records.get(1).get("kind"));
    }

    @Test
    void oldestRecordsAreTrimmedAtTheCap() {
        BanAudit audit = new BanAudit(dir.resolve("ban-audit.yml"), 3);
        for (int i = 1; i <= 4; i++) {
            audit.record("ban", "player" + i, "reason", "Zar", new Date(i * 1000L), null);
        }
        List<Map<String, Object>> records = audit.records();
        assertEquals(3, records.size());
        assertEquals("player2", records.get(0).get("target"));
        assertEquals("player4", records.get(2).get("target"));
    }
}
