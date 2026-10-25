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
package dev.zellys.nexus.chat;

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogScreen;
import dev.zellys.nexus.dialog.PaperDialogs;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public final class ChatMenu {
    private ChatMenu() {
    }

    public static void show(Translator translator, Player player, Set<UUID> shoutEnabled, Set<UUID> chatHidden) {
        show(translator, player, shoutEnabled, chatHidden, null);
    }

    public static void show(Translator translator, Player player, Set<UUID> shoutEnabled, Set<UUID> chatHidden, @Nullable Runnable back) {
        UUID id = player.getUniqueId();
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_CHAT_TITLE)
                .header(TranslationKey.DIALOG_CHAT_ITEM)
                .body(DialogBody.plainMessage(Component.text(translator.get(TranslationKey.DIALOG_CHAT_INV), TextColor.color(DialogPalette.TEXT_WHITE))))
                .body(DialogBody.plainMessage(Component.text(translator.get(TranslationKey.DIALOG_CHAT_ENDER), TextColor.color(DialogPalette.TEXT_WHITE))))
                .body(DialogBody.plainMessage(Component.text(translator.get(TranslationKey.DIALOG_CHAT_LOCAL), TextColor.color(DialogPalette.TEXT_WHITE))))
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2);

        screen.button(PaperDialogs.toggle(translator, TranslationKey.DIALOG_CHAT_SHOUT, shoutEnabled.contains(id), view -> {
            player.performCommand("zn chat shout");
            show(translator, player, shoutEnabled, chatHidden, back);
        }));

        screen.button(PaperDialogs.toggle(translator, TranslationKey.DIALOG_CHAT_HIDDEN, chatHidden.contains(id), view -> {
            player.performCommand("zn chat toggle");
            show(translator, player, shoutEnabled, chatHidden, back);
        }));

        screen.back(back);
        screen.open(player);
    }
}
