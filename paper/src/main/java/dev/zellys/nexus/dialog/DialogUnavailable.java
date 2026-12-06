/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY. See the LICENSE file at the root of this repository.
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
        Messages.send(player, plugin.translator(), reason(DialogBridgeFactory.isPaperDialogAvailable(),
                () -> LegacyClients.belowDialogs(plugin, player)));
    }

    /** A server without the dialog API comes first: no client could see a menu there, and only an admin can fix it. */
    static TranslationKey reason(boolean dialogApi, java.util.function.BooleanSupplier oldClient) {
        if (!dialogApi) {
            return TranslationKey.CMD_DIALOGS_NO_API;
        }
        return oldClient.getAsBoolean() ? TranslationKey.CMD_DIALOGS_OLD_CLIENT : TranslationKey.CMD_DIALOGS_UNAVAILABLE;
    }
}
