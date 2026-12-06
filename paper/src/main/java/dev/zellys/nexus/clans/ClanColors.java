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
package dev.zellys.nexus.clans;

import dev.zellys.nexus.text.Formats;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The clan tag colour: one of the 16 chat colours or a hex value, else {@code naming.default-color}. */
public final class ClanColors {
    /** The 16 chat colours, in palette order. */
    public static final List<String> NAMES = List.of(
            "black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold", "gray",
            "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white");

    private ClanColors() {
    }

    /** A colour name or {@code #RRGGBB}; null for anything else. */
    public static @Nullable TextColor parse(@Nullable String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim().toLowerCase(Locale.ROOT);
        if (value.matches("#[0-9a-f]{6}")) {
            return TextColor.fromHexString(value);
        }
        return NamedTextColor.NAMES.value(value);
    }

    public static @NotNull TextColor of(@Nullable ClanService.Clan clan) {
        TextColor own = clan == null ? null : parse(clan.color);
        return own != null ? own : Formats.color("clans.naming.default-color", NamedTextColor.GOLD);
    }

    /** The tag of {@code clan} in the format {@code formatKey}, with {@code <clan>} and {@code <clan_color>}. */
    public static @NotNull Component tag(@NotNull String formatKey, @NotNull String name, @NotNull TextColor color) {
        return Formats.render(formatKey, Placeholder.unparsed("clan", name), Placeholder.styling("clan_color", color));
    }
}
