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

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import net.kyori.adventure.text.Component;

/** How a config key and its value read in the config editor: a human title and a coloured preview. */
final class ConfigValueText {
    private ConfigValueText() {
    }

    static String formatKeyTitle(String key) {
        if (key == null || key.isEmpty()) return "";
        String[] parts = key.split("\\.");
        StringBuilder sb = new StringBuilder();
        for (int p = 0; p < parts.length; p++) {
            if (p > 0) sb.append(" - ");
            String[] words = parts[p].replace('-', '_').split("_");
            for (int w = 0; w < words.length; w++) {
                if (words[w].isEmpty()) continue;
                if (w > 0) sb.append(" ");
                sb.append(Character.toUpperCase(words[w].charAt(0)));
                if (words[w].length() > 1) {
                    sb.append(words[w].substring(1).toLowerCase(java.util.Locale.ROOT));
                }
            }
        }
        return sb.toString();
    }

    /**
     * MiniMessage or legacy-coded values show rendered, colour values ("green",
     * "#7FD18B") show in that colour, anything else in the value colour. The raw text stays in the tooltip.
     */
    static Component valuePreview(Translator t, String value) {
        if (value == null || value.isEmpty()) {
            return Component.text(t.get(TranslationKey.DIALOG_VALUE_EMPTY), NexusDialogStyles.DARK_GRAY);
        }
        String v = value.trim();
        net.kyori.adventure.text.format.TextColor colour = net.kyori.adventure.text.format.TextColor.fromHexString(v);
        if (colour == null) {
            colour = net.kyori.adventure.text.format.NamedTextColor.NAMES.value(v.toLowerCase(java.util.Locale.ROOT));
        }
        if (colour != null) {
            return Component.text(v, colour);
        }
        if ((v.contains("<") && v.contains(">")) || v.contains("&") || v.contains("§")) {
            try {
                return Component.empty().color(net.kyori.adventure.text.format.NamedTextColor.WHITE)
                        .append(dev.zellys.nexus.text.TextFormat.parse(v));
            } catch (RuntimeException ignored) {
                // Invalid markup: fall through to the plain value.
            }
        }
        return Component.text(v, NexusDialogStyles.textColor());
    }
}
