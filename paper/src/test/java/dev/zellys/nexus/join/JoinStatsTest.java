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
package dev.zellys.nexus.join;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.zellys.nexus.common.store.YamlStore;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JoinStatsTest {

    @TempDir
    Path dir;

    @Test
    void recordCountsEachPlayerOnce() {
        JoinStats stats = new JoinStats(dir.resolve("join-stats.yml"));
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        assertEquals(1, stats.record(first));
        assertEquals(1, stats.record(first));
        assertEquals(2, stats.record(second));
        assertEquals(2, stats.count());
    }

    @Test
    void countsSurviveReload() {
        Path file = dir.resolve("join-stats.yml");
        JoinStats stats = new JoinStats(file);
        UUID id = UUID.randomUUID();
        stats.record(id);

        JoinStats reloaded = new JoinStats(file);
        assertEquals(1, reloaded.count());
        assertEquals(1, reloaded.record(id));
    }

    @Test
    void malformedEntriesAreSkipped() {
        Path file = dir.resolve("join-stats.yml");
        new YamlStore(file).save(Map.of("unique-joins", List.of("not-a-uuid", UUID.randomUUID().toString())));
        JoinStats stats = new JoinStats(file);
        assertEquals(1, stats.count());
    }
}
