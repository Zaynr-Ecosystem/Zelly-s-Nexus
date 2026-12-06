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
package dev.zellys.nexus.ban;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogBodyEntry;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogTextField;
import dev.zellys.nexus.dialog.NexusDialogStyles;
import java.time.Duration;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;

public final class SuspendDialog {
    private SuspendDialog() {
    }

    public static boolean show(ZellysNexus plugin, Player staff, String target, Duration duration, String durationText) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, staff);
        if (bridge == null) {
            return false;
        }
        Translator t = plugin.translator();
        Component title = Component.text(
                NexusDialogStyles.stripColor(t.get(TranslationKey.BAN_DIALOG_SUSPEND_TITLE, target)),
                NexusDialogStyles.PASTEL_CORAL,
                TextDecoration.BOLD
        );
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(
                        NexusDialogStyles.stripColor(t.get(TranslationKey.BAN_DIALOG_SUSPEND_DURATION, durationText)),
                        NexusDialogStyles.SOFT_GRAY
                ))
        );
        DialogTextField field = new DialogTextField(
                "reason",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.BAN_DIALOG_SUSPEND_REASON))),
                "",
                dev.zellys.nexus.dialog.ConfigValueDialog.maxLength(plugin),
                300,
                NexusDialogStyles.stripColor(t.get(TranslationKey.BAN_DIALOG_SUSPEND_BTN)),
                dev.zellys.nexus.dialog.ConfigValueDialog.lines(plugin)
        );
        bridge.showValueInput(staff, title, body, field,
                dev.zellys.nexus.dialog.DialogActionGuard.onceInput(staff.getUniqueId(), "ban:suspend:" + target, reason -> {
                    BanService service = plugin.bans();
                    if (service == null) {
                        return;
                    }
                    service.suspend(target, duration, durationText, reason.isBlank() ? t.get(TranslationKey.TOOLKIT_DEFAULT_SUSPEND_REASON) : reason, staff);
                }), null);
        return true;
    }
}
