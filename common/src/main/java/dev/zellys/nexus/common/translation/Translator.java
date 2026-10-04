/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.common.translation;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.MissingFormatArgumentException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.yaml.snakeyaml.Yaml;

public final class Translator {
    public static final String FALLBACK_LANGUAGE = "en";
    private static final Pattern SPECIFIER = Pattern.compile("%(\\d+\\$)?[-#+ 0,(]*\\d*(?:\\.\\d+)?[a-zA-Z%]");

    public record Part(String text, boolean value) {
    }

    private final String activeLanguage;
    private final Map<String, String> english;
    private final Map<String, String> active;

    public Translator(String language) {
        this.english = load(FALLBACK_LANGUAGE);
        Map<String, String> loaded = FALLBACK_LANGUAGE.equals(language) ? this.english : load(language);
        if (loaded.isEmpty()) {
            loaded = this.english;
            language = FALLBACK_LANGUAGE;
        }
        this.active = loaded;
        this.activeLanguage = language;
    }

    public String get(TranslationKey key) {
        String text = active.get(key.key());
        if (text == null) {
            text = english.get(key.key());
        }
        return text != null ? text : key.key();
    }

    public String get(TranslationKey key, Object... args) {
        Object[] safeArgs = args == null ? new Object[]{null} : args;
        return String.format(get(key), safeArgs);
    }

    public List<Part> parts(TranslationKey key, Object... args) {
        String pattern = get(key);
        Object[] safeArgs = args == null ? new Object[]{null} : args;
        if (safeArgs.length == 0) {
            return List.of(new Part(pattern, false));
        }
        List<Part> parts = new ArrayList<>();
        Matcher matcher = SPECIFIER.matcher(pattern);
        int last = 0;
        int next = 0;
        while (matcher.find()) {
            if (matcher.start() > last) {
                parts.add(new Part(pattern.substring(last, matcher.start()), false));
            }
            String spec = matcher.group();
            if (spec.equals("%%")) {
                parts.add(new Part("%", false));
            } else if (spec.equals("%n")) {
                parts.add(new Part("\n", false));
            } else {
                String explicit = matcher.group(1);
                int index = explicit == null ? next++ : Integer.parseInt(explicit.substring(0, explicit.length() - 1)) - 1;
                if (index >= safeArgs.length) {
                    throw new MissingFormatArgumentException(spec);
                }
                String plain = explicit == null ? spec : "%" + spec.substring(1 + explicit.length());
                parts.add(new Part(String.format(plain, safeArgs[index]), true));
            }
            last = matcher.end();
        }
        if (last < pattern.length()) {
            parts.add(new Part(pattern.substring(last), false));
        }
        return parts;
    }

    public int completion(String language) {
        if (english.isEmpty()) {
            return 0;
        }
        Map<String, String> map = FALLBACK_LANGUAGE.equals(language) ? english : load(language);
        int hit = 0;
        for (TranslationKey key : TranslationKey.values()) {
            if (map.containsKey(key.key())) {
                hit++;
            }
        }
        return (int) Math.round(hit * 100.0 / TranslationKey.values().length);
    }

    public String activeLanguage() {
        return activeLanguage;
    }

    private static Map<String, String> load(String language) {
        String path = "/lang/translations_" + language + ".yml";
        try (InputStream in = Translator.class.getResourceAsStream(path)) {
            if (in == null) {
                return Collections.emptyMap();
            }
            Map<String, Object> raw = new Yaml().load(in);
            if (raw == null) {
                return Collections.emptyMap();
            }
            Map<String, String> out = new HashMap<>();
            flatten("", raw, out);
            return out;
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    @SuppressWarnings("unchecked")
    private static void flatten(String prefix, Map<String, Object> node, Map<String, String> out) {
        for (Map.Entry<String, Object> entry : node.entrySet()) {
            String key = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
            Object value = entry.getValue();
            if (value instanceof Map) {
                flatten(key, (Map<String, Object>) value, out);
            } else if (value != null) {
                out.put(key, String.valueOf(value));
            }
        }
    }
}
