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
package dev.zellys.nexus.inventory;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogScreen;
import dev.zellys.nexus.dialog.PaperDialogs;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import java.util.Objects;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public final class InventoryMenu {
    private InventoryMenu() {
    }

    public static void show(Translator translator, ZellysNexus plugin, Player player) {
        show(translator, plugin, player, null);
    }

    public static void show(Translator translator, ZellysNexus plugin, Player player, @Nullable Runnable back) {
        Runnable self = () -> show(translator, plugin, player, back);
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_INV_TITLE)
                .header(TranslationKey.DIALOG_INV_BODY)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .input(DialogInput.text("target", PaperDialogs.label(translator, TranslationKey.DIALOG_INV_TARGET_PLAYER, DialogPalette.SOFT_BLUE)).maxLength(32).build())
                .columns(2);

        if (player.hasPermission("zn.inventory.see")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_INV_SEE_BTN, DialogPalette.SOFT_BLUE),
                    view -> {
                        String target = Objects.requireNonNullElse(view.getText("target"), "").strip();
                        if (!target.isEmpty()) {
                            player.performCommand("zn inv see " + target);
                        }
                    }));

            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_INV_ENDER_BTN, DialogPalette.SOFT_BLUE),
                    view -> {
                        String target = Objects.requireNonNullElse(view.getText("target"), "").strip();
                        if (!target.isEmpty()) {
                            player.performCommand("zn inv endersee " + target);
                        }
                    }));
        }

        if (player.hasPermission("zn.inventory.clear")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_INV_CLEAR_BTN, DialogPalette.PASTEL_CORAL),
                    view -> {
                        String target = Objects.requireNonNullElse(view.getText("target"), "").strip();
                        if (!target.isEmpty()) {
                            player.performCommand("zn inv clear " + target);
                        }
                    }));
        }

        if (player.hasPermission("zn.inventory.clone")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_INV_CLONE_BTN, DialogPalette.PASTEL_MINT),
                    view -> {
                        String target = Objects.requireNonNullElse(view.getText("target"), "").strip();
                        if (!target.isEmpty()) {
                            player.performCommand("zn inv clone " + target);
                        }
                    }));
        }

        screen.button(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_INV_CLEAR_SELF, DialogPalette.PASTEL_CORAL),
                view -> player.performCommand("zn inv clear")));

        if (player.hasPermission("zn.inventory.rollback")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_INV_ROLLBACK_BTN, DialogPalette.SOFT_BLUE),
                    view -> RollbackMenu.show(translator, player, 0, self)));
        }

        if (player.hasPermission("zn.inventory.admin")) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_INV_RELOAD_BTN, DialogPalette.TEXT_WHITE),
                    view -> {
                        player.performCommand("zn inv reload");
                        show(translator, plugin, player, back);
                    }));
        }

        screen.back(back);
        screen.open(player);
    }
}
