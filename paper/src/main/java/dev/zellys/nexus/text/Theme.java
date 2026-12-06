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
package dev.zellys.nexus.text;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.Tone;
import dev.zellys.nexus.dialog.NexusDialogStyles;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The one palette and message theme, read from the {@code theme:} block of config.yml.
 * Colour roles follow the pastel retro style guide; every value has a default here so an
 * empty or missing block still renders the full theme.
 */
public final class Theme {
    public static final String DEFAULT_PREFIX = "<#C3A6FF>[ZN]</#C3A6FF>";
    private static final Map<String, Integer> DEFAULT_COLORS = Map.ofEntries(
            Map.entry("text", 0xF2F2F2),
            Map.entry("muted", 0xB0B0B8),
            Map.entry("dim", 0x777780),
            Map.entry("info", 0x8FD3FF),
            Map.entry("success", 0x8FEDB7),
            Map.entry("warning", 0xFFE08A),
            Map.entry("error", 0xFF8A8A),
            Map.entry("highlight", 0xFFB38A),
            Map.entry("accent", 0xC3A6FF),
            Map.entry("accent2", 0xFF9ECF),
            Map.entry("shadow", 0x4F7FC4),
            Map.entry("colorblind_on", 0x56B4E9),
            Map.entry("colorblind_off", 0xE69F00));
    private static final Map<Tone, String> DEFAULT_TONES = Map.of(
            Tone.INFO, "info", Tone.HINT, "muted", Tone.ERROR, "error", Tone.TITLE, "accent", Tone.ENTRY, "muted");

    private static final Map<String, Integer> colors = new HashMap<>(DEFAULT_COLORS);
    private static final Map<Tone, Integer> tones = new EnumMap<>(Tone.class);
    private static Component prefix = MiniMessage.miniMessage().deserialize(DEFAULT_PREFIX);
    private static int valueColor = DEFAULT_COLORS.get("highlight");
    private static int errorValueColor = DEFAULT_COLORS.get("highlight");
    private static String symbolOn = "✔";
    private static String symbolOff = "✖";
    private static String colorblindOn = "◆";
    private static String colorblindOff = "◇";

    static {
        apply(null);
    }

    private Theme() {
    }

    /** Re-reads the theme; {@code null} restores every default. */
    public static synchronized void apply(ConfigurationSection theme) {
        colors.clear();
        colors.putAll(DEFAULT_COLORS);
        ConfigurationSection c = theme == null ? null : theme.getConfigurationSection("colors");
        if (c != null) {
            for (String key : c.getKeys(false)) {
                Integer parsed = parseHex(c.getString(key));
                if (parsed != null) {
                    colors.put(key.toLowerCase(Locale.ROOT), parsed);
                }
            }
        }
        ConfigurationSection t = theme == null ? null : theme.getConfigurationSection("tones");
        for (Tone tone : Tone.values()) {
            String raw = t == null ? null : t.getString(tone.name().toLowerCase(Locale.ROOT));
            tones.put(tone, color(raw == null ? DEFAULT_TONES.get(tone) : raw, DEFAULT_TONES.get(tone)));
        }
        valueColor = color(theme == null ? null : theme.getString("values.color"), "highlight");
        errorValueColor = color(theme == null ? null : theme.getString("values.error_color"), "highlight");
        String prefixFormat = theme == null ? DEFAULT_PREFIX : theme.getString("prefix", DEFAULT_PREFIX);
        try {
            prefix = prefixFormat == null || prefixFormat.isBlank()
                    ? Component.empty()
                    : MiniMessage.miniMessage().deserialize(prefixFormat);
        } catch (RuntimeException invalid) {
            prefix = MiniMessage.miniMessage().deserialize(DEFAULT_PREFIX);
        }
        symbolOn = string(theme, "symbols.on", "✔");
        symbolOff = string(theme, "symbols.off", "✖");
        colorblindOn = string(theme, "symbols.colorblind_on", "◆");
        colorblindOff = string(theme, "symbols.colorblind_off", "◇");

        DialogPalette.PASTEL_BLUE = colors.get("accent");
        DialogPalette.SHADOW_BLUE = colors.get("shadow");
        DialogPalette.SOFT_BLUE = colors.get("info");
        DialogPalette.PASTEL_MINT = colors.get("success");
        DialogPalette.PASTEL_CORAL = colors.get("error");
        DialogPalette.PASTEL_GOLD = colors.get("highlight");
        DialogPalette.PASTEL_PURPLE = colors.get("accent2");
        DialogPalette.BULLET_YELLOW = colors.get("warning");
        DialogPalette.TEXT_WHITE = colors.get("text");
        DialogPalette.TEXT_GRAY = colors.get("muted");
        DialogPalette.HINT_GRAY = colors.get("muted");
        DialogPalette.SOFT_GRAY = colors.get("muted");
        NexusDialogStyles.refresh();
    }

    public static int color(String role) {
        return colors.getOrDefault(role, DEFAULT_COLORS.get("text"));
    }

    public static int tone(Tone tone) {
        return tones.get(tone);
    }

    public static int valueColor(Tone tone) {
        return tone == Tone.ERROR ? errorValueColor : valueColor;
    }

    public static Component prefix() {
        return prefix;
    }

    public static String symbol(boolean on, boolean colorblind) {
        return colorblind ? (on ? colorblindOn : colorblindOff) : (on ? symbolOn : symbolOff);
    }

    private static int color(String roleOrHex, String fallbackRole) {
        if (roleOrHex != null) {
            Integer hex = parseHex(roleOrHex);
            if (hex != null) {
                return hex;
            }
            Integer role = colors.get(roleOrHex.toLowerCase(Locale.ROOT));
            if (role != null) {
                return role;
            }
        }
        return colors.get(fallbackRole);
    }

    private static String string(ConfigurationSection theme, String path, String fallback) {
        String value = theme == null ? null : theme.getString(path);
        return value == null ? fallback : value;
    }

    static Integer parseHex(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.trim();
        if (s.startsWith("#")) {
            s = s.substring(1);
        }
        if (s.length() != 6) {
            return null;
        }
        try {
            return Integer.parseInt(s, 16);
        } catch (NumberFormatException notHex) {
            return null;
        }
    }

    /** Convenience for {@link TextColor} users. */
    public static TextColor text(String role) {
        return TextColor.color(color(role));
    }
}
