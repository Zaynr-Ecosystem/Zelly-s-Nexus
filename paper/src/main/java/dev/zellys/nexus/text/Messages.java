/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.text;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.Tone;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

public final class Messages {
    private Messages() {
    }

    public static Component of(Translator translator, TranslationKey key, Object... args) {
        if (key.tone() == Tone.ENTRY) {
            return plain(translator, key, args);
        }
        return Component.text()
                .append(Component.text(translator.get(TranslationKey.PREFIX), TextColor.color(DialogPalette.PASTEL_BLUE), TextDecoration.BOLD))
                .append(Component.space())
                .append(plain(translator, key, args))
                .build();
    }

    public static Component plain(Translator translator, TranslationKey key, Object... args) {
        TextColor text = TextColor.color(textColor(key.tone()));
        TextColor value = TextColor.color(key.tone() == Tone.ERROR ? DialogPalette.TEXT_WHITE : DialogPalette.PASTEL_GOLD);
        TextComponent.Builder line = Component.text();
        for (Translator.Part part : translator.parts(key, args)) {
            line.append(Component.text(part.text(), part.value() ? value : text));
        }
        return line.build();
    }

    private static int textColor(Tone tone) {
        return switch (tone) {
            case ERROR -> DialogPalette.PASTEL_CORAL;
            case HINT, ENTRY -> DialogPalette.TEXT_GRAY;
            case TITLE -> DialogPalette.PASTEL_BLUE;
            case INFO -> DialogPalette.SOFT_BLUE;
        };
    }
}
