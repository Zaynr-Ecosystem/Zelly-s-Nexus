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
package dev.zellys.nexus.ban;

import dev.zellys.nexus.common.store.YamlStore;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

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

    private static final Set<String> BAN_KINDS = Set.of("ban", "banip", "tempban", "tempbanip", "suspend");
    private static final String ID = "ban-id";
    /** No 0/O or 1/I: players retype the id in an appeal. */
    private static final String ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final SecureRandom RANDOM = new SecureRandom();

    /** Returns the short appeal id given to a ban or suspension, or "" for other records. */
    public synchronized String record(String kind, String target, String reason, String staff, Date created, Date expires) {
        Map<String, Object> entry = new LinkedHashMap<>();
        String id = BAN_KINDS.contains(kind) ? id(RANDOM.nextLong()) : "";
        if (!id.isEmpty()) {
            entry.put(ID, id);
        }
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
        return id;
    }

    public synchronized List<Map<String, Object>> records() {
        return List.copyOf(records);
    }

    /** The id of the ban in force for a target: its latest record, when that record is a ban; else "". */
    public synchronized String banId(String target) {
        for (int i = records.size() - 1; i >= 0; i--) {
            Map<String, Object> entry = records.get(i);
            if (String.valueOf(entry.get("target")).equalsIgnoreCase(target)) {
                return String.valueOf(entry.getOrDefault(ID, ""));
            }
        }
        return "";
    }

    /** A stable id for a ban made outside Nexus (vanilla /ban), derived from the target and its creation date. */
    public static String derivedId(String target, Date created) {
        String seed = target.toLowerCase(Locale.ROOT) + '|' + (created != null ? created.getTime() : 0L);
        return id(UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8)).getMostSignificantBits());
    }

    public synchronized boolean needsIds() {
        return records.stream().anyMatch(BanAudit::missingId);
    }

    /** Gives every older ban record an id; returns how many were added. */
    public synchronized int backfillIds() {
        int added = 0;
        for (Map<String, Object> entry : records) {
            if (missingId(entry)) {
                entry.put(ID, id(RANDOM.nextLong()));
                added++;
            }
        }
        if (added > 0) {
            persist();
        }
        return added;
    }

    private static boolean missingId(Map<String, Object> entry) {
        return BAN_KINDS.contains(String.valueOf(entry.get("kind"))) && !entry.containsKey(ID);
    }

    private static String id(long bits) {
        StringBuilder out = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            out.append(ALPHABET.charAt((int) ((bits >>> (i * 5)) & 31)));
        }
        return out.toString();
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

    /**
     * Removes the records about these targets (names, UUIDs or IPs) and blanks the person's name as staff.
     * A record whose target {@code keep} accepts stays, so a ban in force keeps its reason and appeal id.
     */
    public synchronized void forget(Set<String> targets, Set<String> names, java.util.function.Predicate<String> keep) {
        Set<String> lower = new java.util.HashSet<>();
        targets.forEach(target -> lower.add(target.toLowerCase(Locale.ROOT)));
        boolean changed = records.removeIf(entry -> {
            String target = String.valueOf(entry.get("target"));
            return lower.contains(target.toLowerCase(Locale.ROOT)) && !keep.test(target);
        });
        for (int i = 0; i < records.size(); i++) {
            Map<String, Object> entry = records.get(i);
            if (names.stream().anyMatch(name -> name.equalsIgnoreCase(String.valueOf(entry.get("staff"))))) {
                Map<String, Object> copy = new LinkedHashMap<>(entry);
                copy.put("staff", dev.zellys.nexus.privacy.DataScrubber.REDACTED);
                records.set(i, copy);
                changed = true;
            }
        }
        if (changed) {
            persist();
        }
    }

    /** Blanks the address of IP records created before the cutoff, except those {@code keep} accepts. */
    public synchronized int purgeIps(long cutoffMillis, java.util.function.Predicate<String> keep) {
        int removed = 0;
        for (int i = 0; i < records.size(); i++) {
            Map<String, Object> entry = records.get(i);
            String target = String.valueOf(entry.get("target"));
            if (String.valueOf(entry.get("kind")).endsWith("ip")
                    && !dev.zellys.nexus.privacy.DataScrubber.REDACTED.equals(target)
                    && entry.get("created-at") instanceof Number created && created.longValue() < cutoffMillis
                    && !keep.test(target)) {
                Map<String, Object> copy = new LinkedHashMap<>(entry);
                copy.put("target", dev.zellys.nexus.privacy.DataScrubber.REDACTED);
                records.set(i, copy);
                removed++;
            }
        }
        if (removed > 0) {
            persist();
        }
        return removed;
    }

    /**
     * Removes history older than the cutoff: records that are not bans (kicks, lifts, notes) by creation date,
     * and bans or suspensions whose end date has passed. A ban without an end, and any target {@code inForce}
     * accepts, is never removed.
     */
    public synchronized int purgeHistory(long cutoffMillis, java.util.function.Predicate<String> inForce) {
        int before = records.size();
        records.removeIf(entry -> {
            if (inForce.test(String.valueOf(entry.get("target")))) {
                return false;
            }
            boolean ban = BAN_KINDS.contains(String.valueOf(entry.get("kind")));
            if (ban) {
                return entry.get("expires-at") instanceof Number end && end.longValue() < cutoffMillis;
            }
            return entry.get("created-at") instanceof Number created && created.longValue() < cutoffMillis;
        });
        int removed = before - records.size();
        if (removed > 0) {
            persist();
        }
        return removed;
    }
}
