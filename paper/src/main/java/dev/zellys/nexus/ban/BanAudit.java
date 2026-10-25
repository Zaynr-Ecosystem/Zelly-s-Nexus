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

import dev.zellys.nexus.common.store.YamlStore;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BanAudit {
    public static final int DEFAULT_MAX_RECORDS = 10_000;
    private static final String KEY = "records";

    private final YamlStore store;
    private final int maxRecords;
    private final List<Map<String, Object>> records;

    public BanAudit(Path file) {
        this(file, DEFAULT_MAX_RECORDS);
    }

    public BanAudit(Path file, int maxRecords) {
        this.store = new YamlStore(file);
        this.maxRecords = Math.max(1, maxRecords);
        this.records = load();
    }

    public synchronized void record(String kind, String target, String reason, String staff, Date created, Date expires) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("kind", kind);
        entry.put("target", target);
        entry.put("reason", reason);
        entry.put("staff", staff);
        entry.put("created-at", created != null ? created.getTime() : System.currentTimeMillis());
        entry.put("expires-at", expires != null ? expires.getTime() : null);
        records.add(entry);
        while (records.size() > maxRecords) {
            records.remove(0);
        }
        persist();
    }

    public synchronized List<Map<String, Object>> records() {
        return List.copyOf(records);
    }

    private List<Map<String, Object>> load() {
        Object raw = store.load().get(KEY);
        List<Map<String, Object>> out = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    Map<String, Object> entry = new LinkedHashMap<>();
                    map.forEach((key, value) -> entry.put(String.valueOf(key), value));
                    out.add(entry);
                }
            }
        }
        return out;
    }

    private void persist() {
        store.save(Map.of(KEY, new ArrayList<>(records)));
    }
}
