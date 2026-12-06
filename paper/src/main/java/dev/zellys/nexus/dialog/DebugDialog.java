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
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class DebugDialog {
    private DebugDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Component title = Component.text(
            plugin.translator().get(TranslationKey.DIALOG_DEBUG_TITLE),
            NexusDialogStyles.PASTEL_GOLD,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text(plugin.translator().get(TranslationKey.DIALOG_DEBUG_STATUS_BODY), NexusDialogStyles.SOFT_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
            "all",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_DEBUG_RUN_ALL), NexusDialogStyles.PASTEL_MINT),
            Component.text(plugin.translator().get(TranslationKey.MENU_ADMIN_DEBUG_TIP), NexusDialogStyles.DARK_GRAY),
            p -> {
                bridge.closeDialog(p);
                p.performCommand("zn debug all");
            }
        ));

        actions.add(new DialogButton(
            "threads",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_DEBUG_THREADS_BTN), NexusDialogStyles.SOFT_BLUE),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_DEBUG_THREADS_DESC), NexusDialogStyles.DARK_GRAY),
            p -> {
                bridge.closeDialog(p);
                p.performCommand("zn debug threads");
            }
        ));

        actions.add(new DialogButton(
            "translations",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_DEBUG_TRANSLATIONS_BTN), NexusDialogStyles.PASTEL_GOLD),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_DEBUG_TRANSLATIONS_DESC), NexusDialogStyles.DARK_GRAY),
            p -> {
                bridge.closeDialog(p);
                p.performCommand("zn debug translation");
            }
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ADMIN_MENU) {
                AdminMenuDialog.show(plugin, p, DialogOrigin.ROOT_MENU);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, dev.zellys.nexus.dialog.DialogChrome.framed(plugin.translator(), TranslationKey.DIALOG_DEBUG_TITLE, org.bukkit.Material.REDSTONE_TORCH, body), dev.zellys.nexus.dialog.DialogChrome.withSettings(plugin, player, "debug", actions, () -> show(plugin, player, backOrigin)), exit, 2);
    }
}
