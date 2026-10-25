/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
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
                128,
                DialogTextField.DEFAULT_WIDTH,
                NexusDialogStyles.stripColor(t.get(TranslationKey.BAN_DIALOG_SUSPEND_BTN))
        );
        bridge.showValueInput(staff, title, body, field, reason -> {
            BanService service = plugin.bans();
            if (service == null) {
                return;
            }
            service.suspend(target, duration, durationText, reason.isBlank() ? "Suspended by an operator" : reason, staff);
        }, null);
        return true;
    }
}
