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

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.delivery.Delivery;
import dev.zellys.nexus.common.translation.TranslationKey;
import net.kyori.adventure.title.Title;
import org.bukkit.configuration.ConfigurationSection;

import java.time.Duration;

/** The {@code messages.delivery} section of the root config.yml. */
public final class DeliverySettings {
    public static final String PERMISSION = "zn.messages.admin";
    public static final int DEFAULT_THROTTLE_MS = 1500;
    public static final int MAX_THROTTLE_MS = 60_000;
    public static final int MAX_TICKS = 600;

    public enum TitlePart {
        FADE_IN(5), STAY(40), FADE_OUT(10);

        private final int fallback;

        TitlePart(int fallback) {
            this.fallback = fallback;
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static volatile ConfigurationSection section;

    private DeliverySettings() {
    }

    public static void apply(ConfigurationSection delivery) {
        section = delivery;
    }

    public static Delivery.Channel channel(Delivery.Kind kind) {
        Delivery.Channel set = read("kinds." + kind.id());
        return set != null ? set : kind.recommended();
    }

    /** The channel chosen for one message, or null when it follows its kind. */
    public static Delivery.Channel override(TranslationKey key) {
        return read("overrides." + key.key());
    }

    public static Delivery.Channel effective(TranslationKey key) {
        Delivery.Channel own = override(key);
        return own != null ? own : channel(Delivery.kindOf(key));
    }

    public static int throttleMs() {
        ConfigurationSection current = section;
        int ms = current == null ? DEFAULT_THROTTLE_MS : current.getInt("throttle_ms", DEFAULT_THROTTLE_MS);
        return Math.clamp(ms, 0, MAX_THROTTLE_MS);
    }

    public static int ticks(TitlePart part) {
        ConfigurationSection current = section;
        int ticks = current == null ? part.fallback : current.getInt("title_times." + part.id(), part.fallback);
        return Math.clamp(ticks, 0, MAX_TICKS);
    }

    static Title.Times titleTimes() {
        return Title.Times.times(duration(TitlePart.FADE_IN), duration(TitlePart.STAY), duration(TitlePart.FADE_OUT));
    }

    public static void setKind(ZellysNexus plugin, Delivery.Kind kind, Delivery.Channel channel) {
        save(plugin, "kinds." + kind.id(), channel.id());
    }

    /** Sets the channel of one message; null makes it follow its kind again. */
    public static void setOverride(ZellysNexus plugin, TranslationKey key, Delivery.Channel channel) {
        save(plugin, "overrides." + key.key(), channel == null ? null : channel.id());
    }

    public static void allToChat(ZellysNexus plugin) {
        for (Delivery.Kind kind : Delivery.Kind.values()) {
            plugin.getConfig().set(Delivery.PATH + ".kinds." + kind.id(), Delivery.Channel.CHAT.id());
        }
        save(plugin, "overrides", null);
    }

    public static void recommended(ZellysNexus plugin) {
        for (Delivery.Kind kind : Delivery.Kind.values()) {
            plugin.getConfig().set(Delivery.PATH + ".kinds." + kind.id(), kind.recommended().id());
        }
        save(plugin, "throttle_ms", DEFAULT_THROTTLE_MS);
    }

    public static void resetOverrides(ZellysNexus plugin) {
        save(plugin, "overrides", null);
    }

    public static void setThrottleMs(ZellysNexus plugin, int ms) {
        save(plugin, "throttle_ms", Math.clamp(ms, 0, MAX_THROTTLE_MS));
    }

    public static void setTicks(ZellysNexus plugin, TitlePart part, int ticks) {
        save(plugin, "title_times." + part.id(), Math.clamp(ticks, 0, MAX_TICKS));
    }

    private static void save(ZellysNexus plugin, String path, Object value) {
        plugin.getConfig().set(Delivery.PATH + "." + path, value);
        plugin.saveConfig();
        apply(plugin.getConfig().getConfigurationSection(Delivery.PATH));
    }

    private static Delivery.Channel read(String path) {
        ConfigurationSection current = section;
        return current == null ? null : Delivery.Channel.parse(current.getString(path));
    }

    private static Duration duration(TitlePart part) {
        return Duration.ofMillis(ticks(part) * 50L);
    }
}
