/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.dialog;

import dev.zellys.nexus.common.dialog.DialogPalette;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

public final class NexusDialogStyles {
    public static final TextColor SOFT_GRAY = TextColor.color(DialogPalette.SOFT_GRAY);
    public static final TextColor DARK_GRAY = TextColor.color(0x666666);
    public static final TextColor PASTEL_BLUE = TextColor.color(DialogPalette.PASTEL_BLUE);
    public static final TextColor SHADOW_BLUE = TextColor.color(DialogPalette.SHADOW_BLUE);
    public static final TextColor SOFT_BLUE = TextColor.color(DialogPalette.SOFT_BLUE);
    public static final TextColor PASTEL_MINT = TextColor.color(DialogPalette.PASTEL_MINT);
    public static final TextColor PASTEL_CORAL = TextColor.color(DialogPalette.PASTEL_CORAL);
    public static final TextColor PASTEL_GOLD = TextColor.color(DialogPalette.PASTEL_GOLD);
    public static final TextColor PASTEL_PURPLE = TextColor.color(DialogPalette.PASTEL_PURPLE);

    private NexusDialogStyles() {}

    public static String stripColor(String s) {
        if (s == null) {
            return "";
        }
        return s.replaceAll("[\u00a7&][0-9a-fk-orxA-F]", "");
    }

    public static Component indicator(boolean enabled, boolean colorblind) {
        TextColor color = enabled ? PASTEL_MINT : PASTEL_CORAL;
        String symbol = enabled ? "✔" : "✖";
        return Component.text(symbol, color);
    }

    public static String indicatorIcon(boolean enabled) {
        return enabled ? "✔ " : "✖ ";
    }

    public static Component toggleButtonLabel(String title, boolean enabled) {
        TextColor color = enabled ? PASTEL_MINT : PASTEL_CORAL;
        String icon = enabled ? "✔ " : "✖ ";
        return Component.text()
            .append(Component.text(icon, color))
            .append(Component.text(title, NamedTextColor.WHITE))
            .build();
    }

    public static void padToGrid(java.util.List<DialogButton> buttons, int targetSlots) {
        int index = buttons.size();
        while (buttons.size() < targetSlots) {
            buttons.add(new DialogButton("spacer_" + index, Component.empty(), Component.empty(), p -> {}));
            index++;
        }
    }

    public static void padToRowEnd(java.util.List<DialogButton> buttons, int columns) {
        if (columns <= 0 || buttons.isEmpty()) {
            return;
        }
        int remainder = buttons.size() % columns;
        if (remainder != 0) {
            padToGrid(buttons, buttons.size() + (columns - remainder));
        }
    }
}
