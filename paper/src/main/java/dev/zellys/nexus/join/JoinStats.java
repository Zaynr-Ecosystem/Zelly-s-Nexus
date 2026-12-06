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

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.store.YamlStore;
import dev.zellys.nexus.thread.ThreadRouter;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class JoinStats {
    private static final String KEY = "unique-joins";

    private final YamlStore store;
    private final ZellysNexus plugin;
    private final Set<UUID> seen;
    private boolean dirty;

    public JoinStats(Path file) {
        this(file, null);
    }

    public JoinStats(Path file, ZellysNexus plugin) {
        this.store = new YamlStore(file);
        this.plugin = plugin;
        this.seen = load();
    }

    public synchronized int record(UUID id) {
        if (seen.add(id)) {
            List<String> snapshot = seen.stream().map(UUID::toString).toList();
            if (plugin != null && plugin.getServer() != null && plugin.getServer().getAsyncScheduler() != null) {
                dirty = true;
                ThreadRouter.async(plugin, () -> {
                    store.save(Map.of(KEY, snapshot));
                    synchronized (JoinStats.this) {
                        if (seen.size() == snapshot.size()) {
                            dirty = false;
                        }
                    }
                });
            } else {
                store.save(Map.of(KEY, snapshot));
                dirty = false;
            }
        }
        return seen.size();
    }

    public synchronized void flush() {
        if (dirty) {
            store.save(Map.of(KEY, seen.stream().map(UUID::toString).toList()));
            dirty = false;
        }
    }

    public synchronized int count() {
        return seen.size();
    }

    private Set<UUID> load() {
        Set<UUID> out = new LinkedHashSet<>();
        Object raw = store.load().get(KEY);
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                try {
                    out.add(UUID.fromString(String.valueOf(item)));
                } catch (IllegalArgumentException e) { continue; }
            }
        }
        return out;
    }

    public synchronized void forget(Set<UUID> ids) {
        if (seen.removeAll(ids)) {
            store.save(Map.of(KEY, seen.stream().map(UUID::toString).toList()));
        }
    }
}
