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
package dev.zellys.nexus.chat;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.PaperDialogs;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;

final class ChatMenu {
    private ChatMenu() {
    }

    static void show(Translator translator, Player player, Set<UUID> shoutEnabled, Set<UUID> chatHidden) {
        UUID id = player.getUniqueId();
        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_CHAT_TITLE),
                List.of(PaperDialogs.text(translator, TranslationKey.DIALOG_CHAT_ITEM),
                        PaperDialogs.text(translator, TranslationKey.DIALOG_CHAT_INV),
                        PaperDialogs.text(translator, TranslationKey.DIALOG_CHAT_ENDER),
                        PaperDialogs.text(translator, TranslationKey.DIALOG_CHAT_LOCAL)),
                List.of(),
                List.of(PaperDialogs.toggle(translator, TranslationKey.DIALOG_CHAT_SHOUT, shoutEnabled.contains(id), view -> {
                            player.performCommand("zn chat shout");
                            show(translator, player, shoutEnabled, chatHidden);
                        }),
                        PaperDialogs.toggle(translator, TranslationKey.DIALOG_CHAT_HIDDEN, chatHidden.contains(id), view -> {
                            player.performCommand("zn chat toggle");
                            show(translator, player, shoutEnabled, chatHidden);
                        }),
                        PaperDialogs.close(translator)),
                2);
    }
}
