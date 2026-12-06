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

import dev.zellys.nexus.common.store.YamlStore;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.jetbrains.annotations.NotNull;

/**
 * Collects what the data files hold about one person: the record stored under their UUID and the lists
 * that name it. Secrets (password hashes, codes, keys) are replaced, addresses are masked, and the folder of
 * earlier exports is skipped. The read-only counterpart of {@link DataScrubber}.
 */
public final class DataExporter {
    public static final String EXPORTS_DIR = "exports";
    public static final String HIDDEN = "[hidden]";
    private static final Set<String> SKIPPED = Set.of("secret.key", "admin-access.yml");
    private static final Set<String> SECRET_PARTS = Set.of("password", "hash", "salt", "secret", "recovery", "token", "totp");
    private static final Set<String> SECRET_EXACT = Set.of("pin", "code", "key", "otp");

    private DataExporter() {
    }

    /** File name (relative to {@code base}) to the records found in it, keyed by their path inside the file. */
    public static @NotNull Map<String, Map<String, Object>> collect(@NotNull Path base, @NotNull Collection<Path> roots,
                                                                 @NotNull Set<UUID> ids) {
        Set<String> keys = new java.util.LinkedHashSet<>();
        ids.forEach(id -> keys.add(id.toString()));
        Map<String, Map<String, Object>> out = new LinkedHashMap<>();
        for (Path root : roots) {
            for (Path file : files(root)) {
                String fileName = file.getFileName().toString();
                String shown = base.relativize(file).toString().replace('\\', '/');
                if (SKIPPED.contains(fileName) || shown.contains("/" + EXPORTS_DIR + "/") || !fileName.endsWith(".yml")) {
                    if (keys.stream().anyMatch(k -> fileName.startsWith(k + ".")) && !fileName.endsWith(".yml")) {
                        out.computeIfAbsent(shown, f -> new LinkedHashMap<>()).put("(file)", "stored under your id");
                    }
                    continue;
                }
                try {
                    String content = Files.readString(file, StandardCharsets.UTF_8);
                    if (keys.stream().noneMatch(content::contains)) {
                        continue;
                    }
                    Map<String, Object> found = new LinkedHashMap<>();
                    walk(new YamlStore(file).load(), "", keys, found);
                    if (!found.isEmpty()) {
                        out.put(shown, found);
                    }
                } catch (IOException | RuntimeException ignored) {
                    continue;
                }
            }
        }
        return out;
    }

    private static void walk(Object node, String path, Set<String> keys, Map<String, Object> found) {
        if (node instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = String.valueOf(entry.getKey());
                String here = path.isEmpty() ? key : path + "." + key;
                if (keys.contains(key)) {
                    found.put(here, sanitize(key, entry.getValue()));
                } else {
                    walk(entry.getValue(), here, keys, found);
                }
            }
        } else if (node instanceof List<?> list) {
            int listed = 0;
            for (Object item : list) {
                if (item instanceof String text && keys.contains(text)) {
                    listed++;
                } else {
                    walk(item, path, keys, found);
                }
            }
            if (listed > 0) {
                found.put(path, "listed (" + listed + ")");
            }
        }
    }

    /** A copy of the value with secrets replaced and addresses masked. */
    static Object sanitize(String key, Object value) {
        String lower = key == null ? "" : key.toLowerCase(Locale.ROOT);
        if (SECRET_EXACT.contains(lower) || SECRET_PARTS.stream().anyMatch(lower::contains)) {
            return HIDDEN;
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> out = new LinkedHashMap<>();
            map.forEach((k, v) -> out.put(String.valueOf(k), sanitize(String.valueOf(k), v)));
            return out;
        }
        if (value instanceof List<?> list) {
            return list.stream().map(item -> sanitize(key, item)).map(item -> item instanceof String s ? maskIps(s) : item).toList();
        }
        if (value instanceof String text) {
            return maskIps(text);
        }
        return value;
    }

    private static final java.util.regex.Pattern IP = java.util.regex.Pattern.compile(
            "(?<![\\w.])(\\d{1,3}\\.\\d{1,3})\\.\\d{1,3}\\.\\d{1,3}(?!\\w|\\.\\w)");

    /** Keeps the first two parts of an IPv4 address: {@code 192.168.x.x}. */
    public static String maskIps(String text) {
        return IP.matcher(text).replaceAll("$1.x.x");
    }

    private static List<Path> files(Path root) {
        if (root != null && Files.isRegularFile(root)) {
            return List.of(root);
        }
        if (root == null || !Files.isDirectory(root)) {
            return List.of();
        }
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(Files::isRegularFile).toList();
        } catch (IOException e) {
            return List.of();
        }
    }
}
