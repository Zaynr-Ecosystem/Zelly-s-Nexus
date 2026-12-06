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
package dev.zellys.nexus.dialog;

import dev.zellys.nexus.common.translation.Translator;
import java.text.Normalizer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.jetbrains.annotations.NotNull;

/** Finds settings by key, name or explanation in both languages, and remembers each admin's last edits. */
public final class ConfigSearch {
    /** One setting: its module ({@code core} for config.yml) and its key. */
    public record Option(@NotNull String module, @NotNull String key) {
        public @NotNull String id() {
            return module + "." + key;
        }
    }

    private static final Map<UUID, Deque<Option>> RECENT = new ConcurrentHashMap<>();
    private static volatile List<Translator> languages;

    private ConfigSearch() {
    }

    /** Lower case without accents, with key punctuation read as spaces. */
    public static @NotNull String normalize(@NotNull String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT)
            .replaceAll("[\\s_\\-.:|\u203a]+", " ").trim();
    }

    /** True when every word of the query appears in the normalized text. */
    public static boolean matches(@NotNull String haystack, @NotNull String query) {
        String needle = normalize(query);
        if (needle.isEmpty()) {
            return false;
        }
        for (String word : needle.split(" ")) {
            if (!haystack.contains(word)) {
                return false;
            }
        }
        return true;
    }

    /** Everything a setting can be found by. */
    public static @NotNull String haystack(@NotNull Option option) {
        StringBuilder text = new StringBuilder(option.id());
        for (Translator t : languages()) {
            if (!"core".equals(option.module())) {
                text.append(' ').append(t.getModuleTitle(option.module()));
            }
            text.append(' ').append(t.getConfigTitle(option.key()))
                .append(' ').append(t.getConfigSection(option.key()))
                .append(' ').append(t.getConfigUnitHint(option.key()));
        }
        return normalize(NexusDialogStyles.stripColor(text.toString()));
    }

    public static @NotNull List<Option> filter(@NotNull List<Option> options, @NotNull String query) {
        List<Option> found = new ArrayList<>();
        for (Option option : options) {
            if (matches(haystack(option), query)) {
                found.add(option);
            }
        }
        return found;
    }

    private static List<Translator> languages() {
        List<Translator> loaded = languages;
        if (loaded == null) {
            loaded = List.of(new Translator("en"), new Translator("es"));
            languages = loaded;
        }
        return loaded;
    }

    public static void remember(@NotNull UUID admin, @NotNull Option option, int size) {
        Deque<Option> recent = RECENT.computeIfAbsent(admin, id -> new ArrayDeque<>());
        synchronized (recent) {
            recent.remove(option);
            recent.addFirst(option);
            while (recent.size() > Math.max(0, size)) {
                recent.removeLast();
            }
        }
    }

    public static @NotNull List<Option> recent(@NotNull UUID admin) {
        Deque<Option> recent = RECENT.get(admin);
        if (recent == null) {
            return List.of();
        }
        synchronized (recent) {
            return List.copyOf(recent);
        }
    }
}
