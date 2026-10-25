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
package dev.zellys.nexus.integration;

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

public final class IntegrationsMenu {
    private IntegrationsMenu() {
    }

    public static void show(Translator translator, ZellysNexus plugin, Player player) {
        show(translator, plugin, player, null);
    }

    public static void show(Translator translator, ZellysNexus plugin, Player player, @Nullable Runnable back) {
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_INT_TITLE)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .input(DialogInput.text("target", PaperDialogs.label(translator, TranslationKey.DIALOG_INT_PLAYER_INPUT, DialogPalette.SOFT_BLUE)).maxLength(32).build())
                .columns(2);

        screen.button(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_INT_PERMS_LOOKUP, DialogPalette.SOFT_BLUE),
                view -> {
                    String target = Objects.requireNonNullElse(view.getText("target"), "").strip();
                    if (!target.isEmpty()) {
                        player.performCommand("zn int perms " + target);
                    }
                }));

        screen.button(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_INT_BEDROCK_LOOKUP, DialogPalette.SOFT_BLUE),
                view -> {
                    String target = Objects.requireNonNullElse(view.getText("target"), "").strip();
                    if (!target.isEmpty()) {
                        player.performCommand("zn int bedrock " + target);
                    }
                }));

        screen.back(back);
        screen.open(player);
    }
}
