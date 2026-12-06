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

import dev.zellys.nexus.common.store.YamlStore;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MyDataTest {
    private static final UUID ME = UUID.randomUUID();
    private static final UUID OTHER = UUID.randomUUID();

    @TempDir
    Path dir;

    private Path data() throws IOException {
        Path data = Files.createDirectories(dir.resolve("data"));
        new YamlStore(data.resolve("homes.yml")).save(Map.of(
                ME.toString(), Map.of("home", Map.of("x", 1, "y", 64)),
                OTHER.toString(), Map.of("home", Map.of("x", 98765, "y", 70))));
        new YamlStore(data.resolve("auth.yml")).save(Map.of("users", Map.of(
                ME.toString(), Map.of("hash", "$2a$12$secret", "ip", "192.168.4.7", "pin", "pin-7q9", "recovery-code", "rc-zq-7731",
                        "logs", List.of("2026-01-01T00:00:00Z | 10.1.2.3 | login_success")),
                OTHER.toString(), Map.of("hash", "other-hash", "ip", "8.8.8.8"))));
        new YamlStore(data.resolve("joins.yml")).save(Map.of("unique-joins", List.of(ME.toString(), OTHER.toString())));
        new YamlStore(data.resolve("admin-access.yml")).save(Map.of(ME.toString(), "never-exported"));
        return data;
    }

    @Test
    void onlyTheOwnRecordsAreCollected() throws IOException {
        Path data = data();
        Map<String, Map<String, Object>> out = DataExporter.collect(dir, List.of(data), Set.of(ME));
        String text = out.toString();
        assertTrue(out.containsKey("data/homes.yml"));
        assertFalse(text.contains("98765"), "another player's record must not appear");
        assertFalse(text.contains("8.8.8.8") || text.contains("other-hash"));
        assertFalse(out.containsKey("data/admin-access.yml"), "the admin access file is never read");
        assertTrue(out.get("data/joins.yml").containsKey("unique-joins"));
        assertFalse(text.contains(OTHER.toString()));
    }

    @Test
    void secretsAreHiddenAndAddressesShortened() throws IOException {
        Path data = data();
        String text = DataExporter.collect(dir, List.of(data), Set.of(ME)).toString();
        assertFalse(text.contains("$2a$12$secret"), "password hash leaked");
        assertFalse(text.contains("pin-7q9"), "pin leaked");
        assertFalse(text.contains("rc-zq-7731"), "recovery code leaked");
        assertTrue(text.contains(DataExporter.HIDDEN));
        assertFalse(text.contains("192.168.4.7"));
        assertTrue(text.contains("192.168.x.x"));
        assertTrue(text.contains("10.1.x.x"));
    }

    @Test
    void earlierExportsAreNotCollectedAgainAndDeleteRemovesThem() throws IOException {
        Path data = data();
        Path exports = Files.createDirectories(data.resolve(DataExporter.EXPORTS_DIR));
        Path mine = exports.resolve(ME + "-2026-12-03.yml");
        new YamlStore(mine).save(Map.of("player", "Me", "uuid", ME.toString()));
        assertFalse(DataExporter.collect(dir, List.of(data), Set.of(ME)).keySet().stream().anyMatch(k -> k.contains("exports")));
        DataScrubber.Result result = DataScrubber.scrub(List.of(data), Set.of(ME), Set.of("Me"));
        assertFalse(Files.exists(mine), "the player's exports go with the rest of their data");
        assertEquals(1, result.filesDeleted());
    }

    @Test
    void addressMaskKeepsTheFirstTwoParts() {
        assertEquals("a 10.20.x.x b", DataExporter.maskIps("a 10.20.30.40 b"));
        assertEquals("no address", DataExporter.maskIps("no address"));
    }
}
