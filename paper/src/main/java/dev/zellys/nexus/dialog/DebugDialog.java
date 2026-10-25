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
            "System Diagnostics",
            NexusDialogStyles.PASTEL_GOLD,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text("Run health checks and verification suites.", NexusDialogStyles.SOFT_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
            "all",
            Component.text("Run All Diagnostics", NexusDialogStyles.PASTEL_MINT),
            Component.text("Execute full diagnostic suite", NexusDialogStyles.DARK_GRAY),
            p -> {
                bridge.closeDialog(p);
                p.performCommand("zn debug all");
            }
        ));

        actions.add(new DialogButton(
            "threads",
            Component.text("Threads & Folia", NexusDialogStyles.SOFT_BLUE),
            Component.text("Check thread safety and schedulers", NexusDialogStyles.DARK_GRAY),
            p -> {
                bridge.closeDialog(p);
                p.performCommand("zn debug threads");
            }
        ));

        actions.add(new DialogButton(
            "translations",
            Component.text("Translations Health", NexusDialogStyles.PASTEL_GOLD),
            Component.text("Check translation file parity", NexusDialogStyles.DARK_GRAY),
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

        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }
}
