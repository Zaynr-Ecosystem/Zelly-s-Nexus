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
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** File-level removal of one person's data. Works on every store, also those of modules that are off. */
public final class DataScrubber {
    public static final String REDACTED = "[erased]";
    /** Files that hold server secrets keyed by staff, never player records. */
    private static final Set<String> SKIPPED = Set.of("secret.key", "admin-access.yml");
    private static final Pattern IP = Pattern.compile(
            "(?<![\\w.])(?:(?:\\d{1,3}\\.){3}\\d{1,3}|(?:[0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4})(?!\\w|\\.\\w)");
    private static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");

    public record Result(int filesChanged, int filesDeleted, int linesRedacted, List<String> failures) {
        public boolean found() {
            return filesChanged + filesDeleted + linesRedacted > 0;
        }
    }

    private DataScrubber() {
    }

    /** UUIDs stored next to this name (premium, offline and Bedrock identities can differ). */
    public static Set<UUID> idsByName(Path data, String name) {
        Set<UUID> out = new LinkedHashSet<>();
        for (Path file : files(data)) {
            String fileName = file.getFileName().toString();
            if (!fileName.endsWith(".yml") || SKIPPED.contains(fileName)) {
                continue;
            }
            try {
                String content = Files.readString(file, StandardCharsets.UTF_8);
                if (!content.toLowerCase(java.util.Locale.ROOT).contains(name.toLowerCase(java.util.Locale.ROOT))) {
                    continue;
                }
                Map<String, Object> root = new YamlStore(file).load();
                UUID own = uuid(fileName.substring(0, fileName.length() - 4));
                if (own != null && name.equalsIgnoreCase(String.valueOf(root.get("name")))) {
                    out.add(own);
                }
                collectIds(root, name, out);
            } catch (IOException | RuntimeException ignored) {
                continue;
            }
        }
        return out;
    }

    private static void collectIds(Map<?, ?> map, String name, Set<UUID> out) {
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getValue() instanceof Map<?, ?> child) {
                UUID id = uuid(String.valueOf(entry.getKey()));
                if (id != null && name.equalsIgnoreCase(String.valueOf(child.get("name")))) {
                    out.add(id);
                }
                collectIds(child, name, out);
            }
        }
    }

    /**
     * Deletes files named after the player and removes the UUID's map keys and list entries from every YAML file.
     * Message lists in mail.yml and clan bulletin boards also lose the lines that name the player.
     */
    public static Result scrub(Collection<Path> roots, Set<UUID> ids, Set<String> names) {
        int changed = 0;
        int deleted = 0;
        List<String> failures = new ArrayList<>();
        Set<String> keys = new LinkedHashSet<>();
        ids.forEach(id -> keys.add(id.toString()));
        Pattern named = words(names);
        for (Path root : roots) {
            for (Path file : files(root)) {
                String fileName = file.getFileName().toString();
                if (SKIPPED.contains(fileName)) {
                    continue;
                }
                try {
                    if (keys.stream().anyMatch(key -> fileName.startsWith(key + ".") || fileName.startsWith(key + "-"))) {
                        Files.delete(file);
                        deleted++;
                        continue;
                    }
                    // Copies left by a data migration are named "<file>.yml.migrated".
                    String dataName = fileName.replaceFirst("\\.migrated(-\\d+)?$", "");
                    if (!dataName.endsWith(".yml")) {
                        continue;
                    }
                    String content = Files.readString(file, StandardCharsets.UTF_8);
                    boolean messages = dataName.equals("mail.yml") || dataName.equals("clans.yml");
                    if (keys.stream().noneMatch(content::contains)
                            && !(messages && named != null && named.matcher(content).find())) {
                        continue;
                    }
                    YamlStore store = new YamlStore(file);
                    Map<String, Object> data = store.load();
                    boolean[] dirty = {false};
                    Object cleaned = clean(data, keys, null, dataName, named, dirty);
                    if (dirty[0]) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> result = (Map<String, Object>) cleaned;
                        store.save(result);
                        changed++;
                    }
                } catch (IOException | RuntimeException e) {
                    failures.add(file.getFileName() + ": " + e.getMessage());
                }
            }
        }
        return new Result(changed, deleted, 0, failures);
    }

    private static Object clean(Object node, Set<String> keys, String parent, String fileName, Pattern named, boolean[] dirty) {
        if (node instanceof Map<?, ?> map) {
            Map<Object, Object> out = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (keys.contains(String.valueOf(entry.getKey()))) {
                    dirty[0] = true;
                    continue;
                }
                out.put(entry.getKey(), clean(entry.getValue(), keys, String.valueOf(entry.getKey()), fileName, named, dirty));
            }
            return out;
        }
        if (node instanceof List<?> list) {
            boolean messages = named != null && (fileName.equals("mail.yml")
                    || fileName.equals("clans.yml") && "bulletinBoard".equals(parent));
            List<Object> out = new ArrayList<>();
            for (Object item : list) {
                if (item instanceof String text && (keys.contains(text) || messages && named.matcher(text).find())) {
                    dirty[0] = true;
                    continue;
                }
                out.add(clean(item, keys, parent, fileName, named, dirty));
            }
            return out;
        }
        return node;
    }

    /** Replaces the names, UUIDs and IPs in every log file. Other players' parts of a line stay. */
    public static Result redactLogs(Path logs, Collection<String> terms) {
        // whole-word match; a player named like a common word also blanks that word in old logs.
        Pattern pattern = words(terms);
        int lines = 0;
        List<String> failures = new ArrayList<>();
        if (pattern != null) {
            for (Path file : files(logs)) {
                if (!file.getFileName().toString().endsWith(".log")) {
                    continue;
                }
                try {
                    lines += replace(file, pattern);
                } catch (IOException e) {
                    failures.add(file.getFileName() + ": " + e.getMessage());
                }
            }
        }
        return new Result(0, 0, lines, failures);
    }

    /** Blanks every IP address in log files dated before the cutoff. Returns the number of lines changed. */
    public static int redactOldIps(Path logs, LocalDate cutoff) throws IOException {
        int lines = 0;
        for (Path file : files(logs)) {
            String name = file.getFileName().toString();
            Matcher date = DATE.matcher(name);
            if (!name.endsWith(".log") || !date.find()) {
                continue;
            }
            try {
                if (LocalDate.parse(date.group()).isBefore(cutoff)) {
                    lines += replace(file, IP);
                }
            } catch (DateTimeParseException ignored) {
                continue;
            }
        }
        return lines;
    }

    private static int replace(Path file, Pattern pattern) throws IOException {
        // ISO-8859-1 keeps every byte as it was; names, UUIDs and IPs are ASCII.
        List<String> lines = Files.readAllLines(file, StandardCharsets.ISO_8859_1);
        int changed = 0;
        for (int i = 0; i < lines.size(); i++) {
            String next = pattern.matcher(lines.get(i)).replaceAll(REDACTED);
            if (!next.equals(lines.get(i))) {
                lines.set(i, next);
                changed++;
            }
        }
        if (changed > 0) {
            Files.write(file, lines, StandardCharsets.ISO_8859_1);
        }
        return changed;
    }

    /** A case-insensitive whole-word pattern for the terms, or null when there are none. */
    public static Pattern words(Collection<String> terms) {
        List<String> quoted = terms.stream().filter(term -> term != null && !term.isBlank()).map(Pattern::quote).toList();
        return quoted.isEmpty() ? null : Pattern.compile(
                "(?<![\\w])(?:" + String.join("|", quoted) + ")(?!\\w|\\.\\d)", Pattern.CASE_INSENSITIVE);
    }

    /** The old copies a data migration left next to the legacy files, in the plugin folder and under modules. */
    public static List<Path> migratedCopies(Path pluginFolder) {
        List<Path> out = new ArrayList<>();
        try (Stream<Path> top = Files.list(pluginFolder)) {
            top.filter(Files::isRegularFile).forEach(out::add);
        } catch (IOException e) {
            return List.of();
        }
        out.addAll(files(pluginFolder.resolve("modules")));
        out.removeIf(file -> !file.getFileName().toString().contains(".yml.migrated"));
        return out;
    }

    /** Every file under a directory; a regular file stands for itself. */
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

    private static UUID uuid(String value) {
        try {
            return value.length() == 36 ? UUID.fromString(value) : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
