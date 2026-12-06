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
package dev.zellys.nexus.auth;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Data-protection routines over the account map: which IPs are stored, erasing a person, ageing out history. */
final class AuthRetention {
    private AuthRetention() {
    }

    /** Every IP address stored for these accounts, from the account and its history. */
    static Set<String> knownIps(Map<String, Map<String, Object>> users, Set<UUID> ids) {
        Set<String> out = new HashSet<>();
        for (UUID id : ids) {
            Map<String, Object> data = users.get(id.toString());
            if (data == null) {
                continue;
            }
            if (data.get("ip") instanceof String ip) {
                out.add(ip);
            }
            if (data.get("logs") instanceof List<?> logs) {
                for (Object line : logs) {
                    String[] parts = String.valueOf(line).split(" \\| ", 3);
                    if (parts.length == 3) {
                        out.add(parts[1]);
                    }
                }
            }
        }
        // History entries also use this column for "account", "actor:<name>" and "-".
        out.removeIf(ip -> !ip.contains(".") && !ip.matches("[0-9a-fA-F:%]*:[0-9a-fA-F:%]*") || ip.startsWith("actor:"));
        return out;
    }

    /** Replaces the given names in the "actor:" part of every account's history; returns whether anything changed. */
    @SuppressWarnings("unchecked")
    static boolean eraseActorNames(Map<String, Map<String, Object>> users, Set<String> names) {
        boolean changed = false;
        for (Map<String, Object> data : users.values()) {
            if (!(data.get("logs") instanceof List<?> logs)) {
                continue;
            }
            List<String> next = new ArrayList<>((List<String>) logs);
            for (String name : names) {
                next.replaceAll(line -> line.replaceAll("(?i)actor:" + java.util.regex.Pattern.quote(name) + "(?!\\w)", "actor:[erased]"));
            }
            if (!next.equals(logs)) {
                data.put("logs", next);
                changed = true;
            }
        }
        return changed;
    }

    /** Removes login-history lines older than the cutoff (epoch seconds); returns how many were removed. */
    @SuppressWarnings("unchecked")
    static int purgeLoginHistory(Map<String, Map<String, Object>> users, long cutoff) {
        int removed = 0;
        for (Map<String, Object> data : users.values()) {
            if (!(data.get("logs") instanceof List<?> logs)) {
                continue;
            }
            List<String> next = new ArrayList<>();
            for (String line : (List<String>) logs) {
                String[] parts = line.split(" \\| ", 3);
                boolean old = false;
                try {
                    old = Instant.parse(parts[0]).getEpochSecond() < cutoff;
                } catch (java.time.format.DateTimeParseException ignored) {
                    old = false;
                }
                if (old) {
                    removed++;
                } else {
                    next.add(line);
                }
            }
            if (next.size() != logs.size()) {
                data.put("logs", next);
            }
        }
        return removed;
    }

    /** Removes IP addresses older than the cutoff (epoch seconds); returns how many were removed. */
    @SuppressWarnings("unchecked")
    static int purgeIps(Map<String, Map<String, Object>> users, long cutoff) {
        int removed = 0;
        for (Map<String, Object> data : users.values()) {
            if (data.containsKey("ip") && data.get("seen") instanceof Number seen && seen.longValue() < cutoff) {
                data.remove("ip");
                removed++;
            }
            if (!(data.get("logs") instanceof List<?> logs)) {
                continue;
            }
            List<String> next = new ArrayList<>((List<String>) logs);
            for (int i = 0; i < next.size(); i++) {
                String[] parts = next.get(i).split(" \\| ", 3);
                if (parts.length != 3 || !(parts[1].contains(".") || parts[1].contains(":")) || parts[1].startsWith("actor:")) {
                    continue;
                }
                try {
                    if (Instant.parse(parts[0]).getEpochSecond() < cutoff) {
                        next.set(i, parts[0] + " | - | " + parts[2]);
                        removed++;
                    }
                } catch (java.time.format.DateTimeParseException ignored) {
                    continue;
                }
            }
            data.put("logs", next);
        }
        return removed;
    }

    /** Removes the accounts last seen before the cutoff (epoch seconds); returns how many were removed. */
    static int purgeInactive(Map<String, Map<String, Object>> users, long cutoff) {
        int before = users.size();
        users.values().removeIf(data -> data.get("seen") instanceof Number seen && seen.longValue() < cutoff);
        return before - users.size();
    }
}
