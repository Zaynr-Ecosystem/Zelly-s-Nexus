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
package dev.zellys.nexus.inventory;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnapshotStoreTest {
    private static final long DAY = 86_400_000L;

    private static SnapshotStore.Snapshot snap(long id, SnapshotStore.Cause cause) {
        return new SnapshotStore.Snapshot(id, cause, "world", 1, 64, -2, 5, 0.5f, 20, 18, 3, new byte[] {1, 2, 3}, new byte[] {4});
    }

    @Test
    void keepsNewestFirstAndCapsCount(@TempDir Path dir) throws Exception {
        SnapshotStore store = new SnapshotStore(dir);
        UUID id = UUID.randomUUID();
        long now = 10 * DAY;
        for (int i = 0; i < 5; i++) {
            store.add(id, "Steve", snap(now - i * 1000, SnapshotStore.Cause.DEATH), 3, 30, now);
        }
        List<SnapshotStore.Snapshot> list = new SnapshotStore(dir).list(id);
        assertEquals(3, list.size());
        assertEquals(now, list.get(0).id());
        assertTrue(list.get(0).id() > list.get(1).id());
        assertEquals("Steve", new SnapshotStore(dir).nameOf(id));
    }

    @Test
    void dropsSnapshotsPastRetention(@TempDir Path dir) throws Exception {
        SnapshotStore store = new SnapshotStore(dir);
        UUID id = UUID.randomUUID();
        long now = 40 * DAY;
        store.add(id, "Alex", snap(now - 20 * DAY, SnapshotStore.Cause.QUIT), 10, 30, now);
        store.add(id, "Alex", snap(now - DAY, SnapshotStore.Cause.MANUAL), 10, 30, now);
        assertEquals(1, store.prune(10, 7, now));
        assertEquals(1, new SnapshotStore(dir).list(id).size());
        assertEquals(SnapshotStore.Cause.MANUAL, new SnapshotStore(dir).latest(id).cause());
    }

    @Test
    void sameMillisecondGetsAUniqueId(@TempDir Path dir) throws Exception {
        SnapshotStore store = new SnapshotStore(dir);
        UUID id = UUID.randomUUID();
        SnapshotStore.Snapshot first = store.add(id, "Steve", snap(DAY, SnapshotStore.Cause.DEATH), 10, 30, DAY);
        SnapshotStore.Snapshot second = store.add(id, "Steve", snap(DAY, SnapshotStore.Cause.WORLD_CHANGE), 10, 30, DAY);
        assertNotEquals(first.id(), second.id());
        assertEquals(2, store.list(id).size());
        SnapshotStore.Snapshot loaded = new SnapshotStore(dir).get(id, second.id());
        assertEquals(SnapshotStore.Cause.WORLD_CHANGE, loaded.cause());
        assertArrayEquals(new byte[] {1, 2, 3}, loaded.inventory());
        assertArrayEquals(new byte[] {4}, loaded.ender());
    }

    @Test
    void pendingWinsOverStateUntilCleared(@TempDir Path dir) throws Exception {
        SnapshotStore store = new SnapshotStore(dir);
        UUID id = UUID.randomUUID();
        store.saveState(id, new SnapshotStore.State("Steve", 3, 0.25f, new byte[] {9}, new byte[0]));
        assertEquals(3, store.offlineView(id).level());
        assertEquals(id, store.findByName("steve"));
        store.savePending(id, new SnapshotStore.State("Steve", 7, 0.5f, new byte[] {8}, new byte[] {7}));
        SnapshotStore reopened = new SnapshotStore(dir);
        assertEquals(7, reopened.pending(id).level());
        assertArrayEquals(new byte[] {7}, reopened.offlineView(id).ender());
        reopened.clearPending(id);
        assertNull(reopened.pending(id));
        assertEquals(7, reopened.offlineView(id).level());
    }

    @Test
    void causeParsingIgnoresCaseAndDashes() {
        assertEquals(SnapshotStore.Cause.WORLD_CHANGE, SnapshotStore.Cause.parse("world-change"));
        assertNull(SnapshotStore.Cause.parse("nope"));
        assertEquals(SnapshotService.Part.ALL, SnapshotService.Part.parse(null));
        assertEquals(SnapshotService.Part.ENDERCHEST, SnapshotService.Part.parse("ender"));
        assertNull(SnapshotService.Part.parse("hotbar"));
    }

    @Test
    void browserListsOnlinePlayersFirst() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        java.util.Map<UUID, String> names = java.util.Map.of(a, "zed", b, "Amy", c, "bob");
        List<UUID> order = SnapshotBrowser.orderedPlayers(List.of(a, b, c), id -> id.equals(a), names::get);
        assertEquals(List.of(a, b, c), order);
    }
}
