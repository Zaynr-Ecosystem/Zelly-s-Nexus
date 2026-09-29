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
package dev.zellys.nexus.command;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.PaperDialogs;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;

final class RootMenu {
    private RootMenu() {
    }

    static void show(Translator translator, Player player) {
        List<PaperDialogs.Button> buttons = new ArrayList<>();

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_ROOT_AUTH, DialogPalette.SOFT_BLUE),
                view -> player.performCommand("zn auth menu")));

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_ROOT_CLANS, DialogPalette.SOFT_BLUE),
                view -> player.performCommand("zn clans menu")));

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_ROOT_UTILS, DialogPalette.SOFT_BLUE),
                view -> player.performCommand("zn utils menu")));

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_ROOT_INVENTORY, DialogPalette.SOFT_BLUE),
                view -> player.performCommand("zn inventory menu")));

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_ROOT_ITEMEDIT, DialogPalette.SOFT_BLUE),
                view -> player.performCommand("zn itemedit menu")));

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_ROOT_CHAT, DialogPalette.SOFT_BLUE),
                view -> player.performCommand("zn chat menu")));

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_ROOT_TAB, DialogPalette.SOFT_BLUE),
                view -> player.performCommand("zn tab menu")));

        if (player.hasPermission("zn.admin.integrations")) {
            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_ROOT_INTEGRATIONS, DialogPalette.PASTEL_MINT),
                    view -> player.performCommand("zn int menu")));
        } else {
            buttons.add(PaperDialogs.Button.blank());
        }

        if (player.hasPermission("zn.debug")) {
            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_ROOT_DEBUG, DialogPalette.PASTEL_CORAL),
                    view -> player.performCommand("zn debug menu")));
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
                PaperDialogs.title(translator, TranslationKey.DIALOG_ROOT_TITLE),
                List.of(PaperDialogs.text(translator, TranslationKey.DIALOG_ROOT_BODY)),
                List.of(),
                buttons,
                PaperDialogs.COLUMNS);
    }
}
