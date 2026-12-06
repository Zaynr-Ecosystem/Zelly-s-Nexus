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
package dev.zellys.nexus.common.translation;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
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

    private static volatile Path overrideDirectory;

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
        if (key == null) {
            return "";
        }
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

    public static void setOverrideDirectory(Path directory) {
        overrideDirectory = directory;
    }

    private static Map<String, String> load(String language) {
        String path = "/lang/translations_" + language + ".yml";
        Map<String, String> out = new HashMap<>();
        try (InputStream in = Translator.class.getResourceAsStream(path)) {
            if (in == null) {
                return Collections.emptyMap();
            }
            Map<String, Object> raw = new Yaml().load(in);
            if (raw == null) {
                return Collections.emptyMap();
            }
            flatten("", raw, out);
        } catch (Exception e) {
            return Collections.emptyMap();
        }
        Path dir = overrideDirectory;
        if (dir != null) {
            Path file = dir.resolve("translations_" + language + ".yml");
            if (Files.isRegularFile(file)) {
                try (InputStream in = Files.newInputStream(file)) {
                    Map<String, Object> raw = new Yaml().load(in);
                    if (raw != null) {
                        Map<String, String> custom = new HashMap<>();
                        flatten("", raw, custom);
                        custom.values().removeIf(String::isBlank);
                        // An old exported copy must not break a text whose arguments changed: keep the shipped text then.
                        custom.entrySet().removeIf(e -> out.containsKey(e.getKey())
                                && specifiers(out.get(e.getKey())) != specifiers(e.getValue()));
                        out.putAll(custom);
                    }
                } catch (Exception ignored) {
                    return out;
                }
            }
        }
        return out;
    }

    static int specifiers(String text) {
        int count = 0;
        Matcher m = SPECIFIER.matcher(text);
        while (m.find()) {
            if (!m.group().endsWith("%") && !m.group().endsWith("n")) {
                count++;
            }
        }
        return count;
    }

    @SuppressWarnings("unchecked")
    private static void flatten(String prefix, Map<?, ?> node, Map<String, String> out) {
        for (Map.Entry<?, ?> entry : node.entrySet()) {
            String k = String.valueOf(entry.getKey());
            String key = prefix.isEmpty() ? k : prefix + "." + k;
            Object value = entry.getValue();
            if (value instanceof Map<?, ?> m) {
                flatten(key, m, out);
            } else if (value != null) {
                out.put(key, String.valueOf(value));
            }
        }
    }
    public String getRaw(String key) {
        if (key == null) {
            return "";
        }
        String text = active.get(key);
        if (text == null) {
            text = english.get(key);
        }
        return text != null ? text : key;
    }

    public String getModuleTitle(String moduleId) {
        String key = "module." + moduleId + ".title";
        String val = active.get(key);
        if (val == null) {
            val = english.get(key);
        }
        if (val != null) {
            return val;
        }
        return Character.toUpperCase(moduleId.charAt(0)) + moduleId.substring(1).replace('_', ' ');
    }

    public String getModuleDescription(String moduleId) {
        String key = "module." + moduleId + ".description";
        String val = active.get(key);
        if (val == null) {
            val = english.get(key);
        }
        return val != null ? val : "";
    }

    public String getHelp(String name) {
        String key = "help." + name;
        String val = active.get(key);
        if (val == null) {
            val = english.get(key);
        }
        return val != null ? val : "";
    }

    public String getConfigLabel(String key) {
        String path = "cfg." + key;
        String val = active.get(path);
        if (val == null) {
            val = english.get(path);
        }
        return val != null ? val : "";
    }

    private String lookup(String path) {
        String val = active.get(path);
        return val != null ? val : english.get(path);
    }

    /** Human label for a config key: explicit {@code cfg.<key>} entry, else translated word by word. */
    public String getConfigTitle(String key) {
        String explicit = lookup("cfg." + key);
        if (explicit != null) {
            return explicit;
        }
        StringBuilder sb = new StringBuilder();
        String[] parts = key.split("\\.");
        for (int p = 0; p < parts.length; p++) {
            if (p > 0) {
                sb.append(" - ");
            }
            String[] words = parts[p].replace('-', '_').split("_");
            boolean first = true;
            for (String w : words) {
                if (w.isEmpty()) {
                    continue;
                }
                String lw = w.toLowerCase(java.util.Locale.ROOT);
                String tr = lookup("cfgword." + lw);
                String word = tr != null ? tr : lw;
                if (!first) {
                    sb.append(' ');
                } else {
                    word = Character.toUpperCase(word.charAt(0)) + word.substring(1);
                }
                sb.append(word);
                first = false;
            }
        }
        return sb.toString();
    }

    /** Unit hint ("Unit: seconds") inferred from the key words, or an empty string. */
    public String getConfigUnitHint(String key) {
        String hint = lookup("cfghint." + key);
        if (hint != null) {
            return hint;
        }
        String[] words = key.replace('.', '_').replace('-', '_').toLowerCase(java.util.Locale.ROOT).split("_");
        for (int i = words.length - 1; i >= 0; i--) {
            String unit = lookup("cfgunit." + words[i]);
            if (unit != null) {
                String fmt = lookup("cfgmeta.unit");
                return fmt != null ? String.format(fmt, unit) : unit;
            }
        }
        return "";
    }

    /** Parent section of a key as a readable path, or an empty string for top-level keys. */
    public String getConfigSection(String key) {
        int dot = key.lastIndexOf('.');
        if (dot < 0) {
            return "";
        }
        String fmt = lookup("cfgmeta.section");
        String prefix = key.substring(0, dot);
        String named = lookup("cfgsec." + prefix);
        String sec = named != null ? named : getConfigTitle(prefix).replace(" - ", " › ");
        return fmt != null ? String.format(fmt, sec) : sec;
    }
}
