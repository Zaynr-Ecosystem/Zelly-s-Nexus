/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class MessagesTest {
    private final Translator translator = new Translator("en");

    @Test
    void infoMessageHasPrefixAndHighlightsValues() {
        Component message = Messages.of(translator, TranslationKey.TOOLKIT_HOME_SET, "base");
        assertEquals(translator.get(TranslationKey.PREFIX) + " " + translator.get(TranslationKey.TOOLKIT_HOME_SET, "base"),
                PlainTextComponentSerializer.plainText().serialize(message));
        List<TextComponent> leaves = leaves(message);
        assertEquals(TextColor.color(DialogPalette.PASTEL_BLUE), leaves.get(0).color());
        assertTrue(leaves.stream().anyMatch(leaf -> leaf.content().equals("base") && TextColor.color(DialogPalette.PASTEL_GOLD).equals(leaf.color())));
        assertTrue(leaves.stream().anyMatch(leaf -> TextColor.color(DialogPalette.SOFT_BLUE).equals(leaf.color())));
    }

    @Test
    void errorMessageUsesCoral() {
        List<TextComponent> leaves = leaves(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
        assertEquals(TextColor.color(DialogPalette.PASTEL_CORAL), leaves.get(leaves.size() - 1).color());
    }

    @Test
    void entryHasNoPrefix() {
        Component entry = Messages.of(translator, TranslationKey.CMD_HELP_ENTRY, "auth", "login");
        assertEquals(translator.get(TranslationKey.CMD_HELP_ENTRY, "auth", "login"), PlainTextComponentSerializer.plainText().serialize(entry));
    }

    private static List<TextComponent> leaves(Component component) {
        List<TextComponent> out = new ArrayList<>();
        if (component instanceof TextComponent text && !text.content().isEmpty()) {
            out.add(text);
        }
        component.children().forEach(child -> out.addAll(leaves(child)));
        return out;
    }
}
