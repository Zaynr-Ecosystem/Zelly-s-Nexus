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
package dev.zellys.nexus.debug;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.PaperDialogs;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;

final class DebugMenu {
    private static final List<String> AREAS = List.of("translation", "auth", "clans", "files", "essentials", "threads", "world");

    private DebugMenu() {
    }

    static void show(Translator translator, Player player) {
        List<PaperDialogs.Button> buttons = new ArrayList<>();

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_DEBUG_RUN_ALL, DialogPalette.PASTEL_MINT),
                view -> player.performCommand("zn debug all")));

        for (String area : AREAS) {
            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_DEBUG_AREA_BTN, DialogPalette.SOFT_BLUE, area),
                    view -> player.performCommand("zn debug " + area)));
        }

        while (buttons.size() % PaperDialogs.COLUMNS != 0) {
            buttons.add(PaperDialogs.Button.blank());
        }
        buttons.add(PaperDialogs.Button.blank());
        buttons.add(PaperDialogs.close(translator));
        buttons.add(PaperDialogs.Button.blank());

        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_DEBUG_TITLE),
                List.of(PaperDialogs.text(translator, TranslationKey.DIALOG_DEBUG_STATUS_BODY)),
                List.of(),
                buttons,
                PaperDialogs.COLUMNS);
    }
}
