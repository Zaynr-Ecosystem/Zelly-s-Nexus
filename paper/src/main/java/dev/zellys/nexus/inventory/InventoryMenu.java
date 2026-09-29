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
package dev.zellys.nexus.inventory;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.PaperDialogs;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.bukkit.entity.Player;

final class InventoryMenu {
    private InventoryMenu() {
    }

    static void show(Translator translator, ZellysNexus plugin, Player player) {
        List<PaperDialogs.Button> buttons = new ArrayList<>();

        if (player.hasPermission("zn.inventory.see")) {
            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_INV_SEE_BTN, DialogPalette.SOFT_BLUE),
                    view -> {
                        String target = Objects.requireNonNullElse(view.getText("target"), "").strip();
                        if (!target.isEmpty()) {
                            player.performCommand("zn inv see " + target);
                        }
                    }));

            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_INV_ENDER_BTN, DialogPalette.SOFT_BLUE),
                    view -> {
                        String target = Objects.requireNonNullElse(view.getText("target"), "").strip();
                        if (!target.isEmpty()) {
                            player.performCommand("zn inv endersee " + target);
                        }
                    }));
        } else {
            buttons.add(PaperDialogs.Button.blank());
            buttons.add(PaperDialogs.Button.blank());
        }

        if (player.hasPermission("zn.inventory.clear")) {
            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_INV_CLEAR_BTN, DialogPalette.PASTEL_CORAL),
                    view -> {
                        String target = Objects.requireNonNullElse(view.getText("target"), "").strip();
                        if (!target.isEmpty()) {
                            player.performCommand("zn inv clear " + target);
                        }
                    }));
        } else {
            buttons.add(PaperDialogs.Button.blank());
        }

        if (player.hasPermission("zn.inventory.clone")) {
            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_INV_CLONE_BTN, DialogPalette.PASTEL_MINT),
                    view -> {
                        String target = Objects.requireNonNullElse(view.getText("target"), "").strip();
                        if (!target.isEmpty()) {
                            player.performCommand("zn inv clone " + target);
                        }
                    }));
        } else {
            buttons.add(PaperDialogs.Button.blank());
        }

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_INV_CLEAR_SELF, DialogPalette.PASTEL_CORAL),
                view -> player.performCommand("zn inv clear")));

        if (player.hasPermission("zn.inventory.rollback")) {
            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_INV_ROLLBACK_BTN, DialogPalette.SOFT_BLUE),
                    view -> RollbackMenu.show(translator, player, 0)));
        } else {
            buttons.add(PaperDialogs.Button.blank());
        }

        if (player.hasPermission("zn.inventory.admin")) {
            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_INV_RELOAD_BTN, DialogPalette.TEXT_WHITE),
                    view -> {
                        player.performCommand("zn inv reload");
                        show(translator, plugin, player);
                    }));
        } else {
            buttons.add(PaperDialogs.Button.blank());
        }

        while (buttons.size() % PaperDialogs.COLUMNS != 0) {
            buttons.add(PaperDialogs.Button.blank());
        }
        buttons.add(PaperDialogs.Button.blank());
        buttons.add(PaperDialogs.close(translator));
        buttons.add(PaperDialogs.Button.blank());

        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_INV_TITLE),
                List.of(PaperDialogs.text(translator, TranslationKey.DIALOG_INV_BODY)),
                List.of(DialogInput.text("target", PaperDialogs.label(translator, TranslationKey.DIALOG_INV_TARGET_PLAYER, DialogPalette.SOFT_BLUE)).maxLength(32).build()),
                buttons,
                PaperDialogs.COLUMNS);
    }
}
