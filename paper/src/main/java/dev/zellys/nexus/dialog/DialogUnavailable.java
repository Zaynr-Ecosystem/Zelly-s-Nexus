/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.dialog;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.Messages;
import org.bukkit.entity.Player;

public final class DialogUnavailable {
    private DialogUnavailable() {
    }

    public static void notify(ZellysNexus plugin, Player player) {
        player.sendMessage(Messages.of(plugin.translator(), TranslationKey.CMD_DIALOGS_UNAVAILABLE));
    }
}
