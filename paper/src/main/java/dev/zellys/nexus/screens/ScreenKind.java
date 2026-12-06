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
package dev.zellys.nexus.screens;

import dev.zellys.nexus.common.translation.TranslationKey;
import java.util.Locale;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** One disconnect screen: its config id, default text, menu name and icon. */
public enum ScreenKind {
    BAN(TranslationKey.SCREEN_BAN, TranslationKey.MENU_SCREENS_KIND_BAN, Material.BARRIER),
    TEMPBAN(TranslationKey.SCREEN_TEMPBAN, TranslationKey.MENU_SCREENS_KIND_TEMPBAN, Material.CLOCK),
    KICK(TranslationKey.SCREEN_KICK, TranslationKey.MENU_SCREENS_KIND_KICK, Material.LEATHER_BOOTS),
    SUSPEND(TranslationKey.SCREEN_SUSPEND, TranslationKey.MENU_SCREENS_KIND_SUSPEND, Material.IRON_BARS),
    STOP(TranslationKey.SCREEN_STOP, TranslationKey.MENU_SCREENS_KIND_STOP, Material.REDSTONE_BLOCK),
    RESTART(TranslationKey.SCREEN_RESTART, TranslationKey.MENU_SCREENS_KIND_RESTART, Material.REPEATER),
    WHITELIST(TranslationKey.SCREEN_WHITELIST, TranslationKey.MENU_SCREENS_KIND_WHITELIST, Material.PAPER),
    MAINTENANCE(TranslationKey.SCREEN_MAINTENANCE, TranslationKey.MENU_SCREENS_KIND_MAINTENANCE, Material.IRON_PICKAXE),
    FULL(TranslationKey.SCREEN_FULL, TranslationKey.MENU_SCREENS_KIND_FULL, Material.CHEST);

    private final TranslationKey text;
    private final TranslationKey title;
    private final Material icon;

    ScreenKind(TranslationKey text, TranslationKey title, Material icon) {
        this.text = text;
        this.title = title;
        this.icon = icon;
    }

    public @NotNull String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Language key of the default template. */
    public @NotNull TranslationKey text() {
        return text;
    }

    /** Language key of the name shown in menus and commands. */
    public @NotNull TranslationKey title() {
        return title;
    }

    public @NotNull Material icon() {
        return icon;
    }

    public static @Nullable ScreenKind byId(@Nullable String id) {
        for (ScreenKind kind : values()) {
            if (kind.id().equalsIgnoreCase(id)) {
                return kind;
            }
        }
        return null;
    }
}
