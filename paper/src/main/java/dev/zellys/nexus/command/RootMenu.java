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
package dev.zellys.nexus.command;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogScreen;
import dev.zellys.nexus.dialog.PaperDialogs;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

final class RootMenu {
    private RootMenu() {
    }

    static void show(Translator translator, MenuRegistry registry, Player player) {
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_ROOT_TITLE)
                .header(TranslationKey.DIALOG_ROOT_BODY)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2);

        for (MenuRegistry.MenuEntry entry : registry.entries()) {
            if (!entry.visible().test(player)) {
                continue;
            }
            Component label = null;
            if (entry.customLabel() != null) {
                try {
                    label = entry.customLabel().apply(player);
                } catch (Exception ignored) {
                }
            }
            if (label == null && entry.label() != null) {
                label = Component.text(translator.get(entry.label()), TextColor.color(entry.accent()));
            }
            if (label == null) {
                label = Component.text(entry.id(), TextColor.color(entry.accent() != 0 ? entry.accent() : dev.zellys.nexus.common.dialog.DialogPalette.SOFT_BLUE));
            }

            Component tip = entry.tooltip() != null
                    ? DialogScreen.tooltip(translator, entry.tooltip(), entry.accent())
                    : null;

            screen.button(new PaperDialogs.Button(label, tip, view -> entry.opener().accept(player, () -> show(translator, registry, player))));
        }

        screen.back(null);
        screen.open(player);
    }
}
