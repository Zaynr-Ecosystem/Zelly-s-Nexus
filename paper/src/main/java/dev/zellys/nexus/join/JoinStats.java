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

import dev.zellys.nexus.common.store.YamlStore;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class JoinStats {
    private static final String KEY = "unique-joins";

    private final YamlStore store;
    private final Set<UUID> seen;

    public JoinStats(Path file) {
        this.store = new YamlStore(file);
        this.seen = load();
    }

    public synchronized int record(UUID id) {
        if (seen.add(id)) {
            store.save(Map.of(KEY, seen.stream().map(UUID::toString).toList()));
        }
        return seen.size();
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
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return out;
    }
}
