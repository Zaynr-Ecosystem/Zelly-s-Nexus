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
package dev.zellys.nexus.debug;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogScreen;
import dev.zellys.nexus.dialog.PaperDialogs;
import java.util.List;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public final class DebugMenu {
    private static final List<String> AREAS = List.of("translation", "auth", "clans", "files", "toolkit", "threads", "world");

    private DebugMenu() {
    }

    public static void show(Translator translator, Player player) {
        show(translator, player, null);
    }

    public static void show(Translator translator, Player player, @Nullable Runnable back) {
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_DEBUG_TITLE)
                .header(TranslationKey.DIALOG_DEBUG_STATUS_BODY)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2);

        screen.button(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_DEBUG_RUN_ALL, DialogPalette.PASTEL_MINT),
                view -> player.performCommand("zn debug all")));

        for (String area : AREAS) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_DEBUG_AREA_BTN, DialogPalette.SOFT_BLUE, area),
                    view -> player.performCommand("zn debug " + area)));
        }

        screen.back(back);
        screen.open(player);
    }
}
