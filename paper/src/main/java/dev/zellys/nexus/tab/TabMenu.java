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
package dev.zellys.nexus.tab;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogScreen;
import dev.zellys.nexus.dialog.PaperDialogs;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

final class TabMenu {
    private TabMenu() {
    }

    static void show(Translator translator, ZellysNexus plugin, Set<UUID> disabled, Player player) {
        show(translator, plugin, disabled, player, null);
    }

    static void show(Translator translator, ZellysNexus plugin, Set<UUID> disabled, Player player, @Nullable Runnable back) {
        int teams = plugin.getServer().getScoreboardManager().getMainScoreboard().getTeams().size();
        int online = plugin.getServer().getOnlinePlayers().size();
        boolean enabled = !disabled.contains(player.getUniqueId());

        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_TAB_TITLE)
                .header(TranslationKey.DIALOG_TAB_STATUS_BODY, teams, online)
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2);

        screen.button(PaperDialogs.toggle(translator, TranslationKey.DIALOG_TAB_TOGGLE_BTN, enabled, view -> {
            player.performCommand("zn tab toggle");
            show(translator, plugin, disabled, player, back);
        }));

        if (player.hasPermission(TabSubcommand.RELOAD_PERMISSION)) {
            screen.button(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_TAB_RELOAD_BTN, DialogPalette.PASTEL_MINT),
                    view -> {
                        player.performCommand("zn tab reload");
                        show(translator, plugin, disabled, player, back);
                    }));
        }

        screen.back(back);
        screen.open(player);
    }
}
