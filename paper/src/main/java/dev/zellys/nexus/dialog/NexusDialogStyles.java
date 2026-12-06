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

import dev.zellys.nexus.common.dialog.DialogPalette;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;

public final class NexusDialogStyles {
    public static TextColor SOFT_GRAY = TextColor.color(DialogPalette.SOFT_GRAY);
    public static TextColor DARK_GRAY = TextColor.color(dev.zellys.nexus.text.Theme.color("dim"));
    public static TextColor PASTEL_BLUE = TextColor.color(DialogPalette.PASTEL_BLUE);
    public static TextColor SHADOW_BLUE = TextColor.color(DialogPalette.SHADOW_BLUE);
    public static TextColor SOFT_BLUE = TextColor.color(DialogPalette.SOFT_BLUE);
    public static TextColor PASTEL_MINT = TextColor.color(DialogPalette.PASTEL_MINT);
    public static TextColor PASTEL_CORAL = TextColor.color(DialogPalette.PASTEL_CORAL);
    public static TextColor CB_ON = TextColor.color(dev.zellys.nexus.text.Theme.color("colorblind_on"));
    public static TextColor CB_OFF = TextColor.color(dev.zellys.nexus.text.Theme.color("colorblind_off"));
    public static TextColor PASTEL_GOLD = TextColor.color(DialogPalette.PASTEL_GOLD);
    public static TextColor PASTEL_PURPLE = TextColor.color(DialogPalette.PASTEL_PURPLE);

    private NexusDialogStyles() {}

    /** Re-reads every colour after the theme changes. */
    public static void refresh() {
        SOFT_GRAY = TextColor.color(DialogPalette.SOFT_GRAY);
        DARK_GRAY = TextColor.color(dev.zellys.nexus.text.Theme.color("dim"));
        PASTEL_BLUE = TextColor.color(DialogPalette.PASTEL_BLUE);
        SHADOW_BLUE = TextColor.color(DialogPalette.SHADOW_BLUE);
        SOFT_BLUE = TextColor.color(DialogPalette.SOFT_BLUE);
        PASTEL_MINT = TextColor.color(DialogPalette.PASTEL_MINT);
        PASTEL_CORAL = TextColor.color(DialogPalette.PASTEL_CORAL);
        CB_ON = TextColor.color(dev.zellys.nexus.text.Theme.color("colorblind_on"));
        CB_OFF = TextColor.color(dev.zellys.nexus.text.Theme.color("colorblind_off"));
        PASTEL_GOLD = TextColor.color(DialogPalette.PASTEL_GOLD);
        PASTEL_PURPLE = TextColor.color(DialogPalette.PASTEL_PURPLE);
    }

    public static String stripColor(String s) {
        if (s == null) {
            return "";
        }
        return s.replaceAll("[\u00a7&][0-9a-fk-orxA-F]", "");
    }

    public static Component indicator(boolean enabled, boolean colorblind) {
        TextColor color = colorblind ? (enabled ? CB_ON : CB_OFF) : (enabled ? stateOn : stateOff);
        String symbol = dev.zellys.nexus.text.Theme.symbol(enabled, colorblind);
        return Component.text(symbol, color);
    }

    private static volatile TextColor stateOn = TextColor.color(0x55FF55);
    private static volatile TextColor stateOff = TextColor.color(0xAAAAAA);
    private static volatile TextColor numberValue = TextColor.color(0x55FFFF);
    private static volatile TextColor textValue = TextColor.color(0xFFFF55);

    /** Reads {@code dialog.colors.*}; an unreadable colour keeps its default. */
    public static void configure(org.bukkit.configuration.Configuration config) {
        stateOn = hex(config.getString("dialog.colors.on"), 0x55FF55);
        stateOff = hex(config.getString("dialog.colors.off"), 0xAAAAAA);
        numberValue = hex(config.getString("dialog.colors.number"), 0x55FFFF);
        textValue = hex(config.getString("dialog.colors.text"), 0xFFFF55);
    }

    private static TextColor hex(String raw, int fallback) {
        TextColor parsed = raw == null ? null : TextColor.fromHexString(raw.trim());
        return parsed != null ? parsed : TextColor.color(fallback);
    }

    public static TextColor numberColor() {
        return numberValue;
    }

    public static TextColor textColor() {
        return textValue;
    }

    public static Component toggleButtonLabel(String title, boolean enabled) {
        return toggleButtonLabel(title, enabled, false);
    }

    public static Component toggleButtonLabel(String title, boolean enabled, boolean colorblind) {
        TextColor color = colorblind ? (enabled ? CB_ON : CB_OFF) : (enabled ? stateOn : stateOff);
        String icon = dev.zellys.nexus.text.Theme.symbol(enabled, colorblind) + " ";
        return Component.text(icon, color)
            .append(Component.text(title, enabled ? TextColor.color(DialogPalette.TEXT_WHITE) : SOFT_GRAY));
    }
}
