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

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.ConfigurationSection;

/**
 * MiniMessage formats for chat-facing lines (death, advancement, clan tag, ping, clan chat),
 * read from the module configs so servers can restyle them. Every key has a default here.
 */
public final class Formats {
    private static final Map<String, String> DEFAULTS = Map.ofEntries(
            Map.entry("chat.death.prefix", "<red>☠ </red>"),
            Map.entry("chat.death.message-color", "gray"),
            Map.entry("chat.death.coords-format", "<dark_gray> (<x>, <y>, <z>)</dark_gray>"),
            Map.entry("chat.advancement.format", "<yellow><player></yellow><white> <action> [</white><title><white>]</white>"),
            Map.entry("chat.advancement.title-color", "green"),
            Map.entry("chat.advancement.challenge-color", "dark_purple"),
            Map.entry("chat.formatting.clan-tag-format", "<clan_color>[<clan>] </clan_color>"),
            Map.entry("chat.formatting.channel-marker.global", ""),
            Map.entry("chat.formatting.channel-marker.local", "<dark_gray>[L] </dark_gray>"),
            Map.entry("clans.naming.default-color", "gold"),
            Map.entry("chat.formatting.item-display-format", "<aqua>[<item> x<amount>]</aqua>"),
            Map.entry("tab.tablist.clan-tag-format", "<clan_color>[<clan>] </clan_color>"),
            Map.entry("tab.tablist.ping-format", " (<ping>ms)"),
            Map.entry("tab.tablist.ping.good-below", "60"),
            Map.entry("tab.tablist.ping.ok-below", "140"),
            Map.entry("tab.tablist.ping.colors.good", "green"),
            Map.entry("tab.tablist.ping.colors.ok", "yellow"),
            Map.entry("tab.tablist.ping.colors.bad", "red"),
            Map.entry("clans.chat.format", "<gold>[Clan] </gold><yellow><player>: </yellow><white><message>"));
    private static final Map<String, String> values = new HashMap<>();

    private Formats() {
    }

    /** Reloads the overrides; any section may be {@code null}. */
    public static synchronized void apply(ConfigurationSection chat, ConfigurationSection tab, ConfigurationSection clans) {
        values.clear();
        read(chat, "chat.");
        read(tab, "tab.");
        read(clans, "clans.");
    }

    private static void read(ConfigurationSection section, String prefix) {
        if (section == null) {
            return;
        }
        for (String key : DEFAULTS.keySet()) {
            if (key.startsWith(prefix)) {
                String local = key.substring(prefix.length());
                if (section.isSet(local)) {
                    String v = section.getString(local);
                    if (v != null) {
                        values.put(key, v);
                    }
                }
            }
        }
    }

    public static synchronized String get(String key) {
        String v = values.get(key);
        return v != null ? v : DEFAULTS.get(key);
    }

    public static int getInt(String key) {
        try {
            return Integer.parseInt(get(key).trim());
        } catch (NumberFormatException e) {
            return Integer.parseInt(DEFAULTS.get(key));
        }
    }

    /** Renders {@code key}; a broken override falls back to the default format. */
    public static Component render(String key, TagResolver... resolvers) {
        try {
            return MiniMessage.miniMessage().deserialize(get(key), resolvers);
        } catch (RuntimeException invalid) {
            return MiniMessage.miniMessage().deserialize(DEFAULTS.get(key), resolvers);
        }
    }

    /** A colour name ("red") or hex ("#FF0000"); falls back to {@code fallback}. */
    public static TextColor color(String key, TextColor fallback) {
        String raw = get(key);
        TextColor c = raw == null ? null
                : (raw.startsWith("#") ? TextColor.fromHexString(raw) : NamedTextColor.NAMES.value(raw.toLowerCase(Locale.ROOT)));
        return c != null ? c : fallback;
    }
}
