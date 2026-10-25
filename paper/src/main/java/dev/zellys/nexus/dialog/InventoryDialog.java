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

public final class InventoryDialog {
    private InventoryDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Component title = Component.text(
            "Inventory Management",
            NexusDialogStyles.SOFT_BLUE,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text("Player inventory history, snapshots and rollbacks.", NexusDialogStyles.SOFT_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();

        if (canUse(player, "clear")) {
            actions.add(new DialogButton(
                "clear",
                Component.text("Clear Inventory", NexusDialogStyles.PASTEL_CORAL),
                Component.text("Empty inventory contents", NexusDialogStyles.DARK_GRAY),
                p -> {
                    bridge.closeDialog(p);
                    p.performCommand("zn inv clear");
                }
            ));
        }

        if (canUse(player, "rollback")) {
            actions.add(new DialogButton(
                "rollback",
                Component.text("Inventory Rollback Snapshots", NexusDialogStyles.PASTEL_GOLD),
                Component.text("Inspect and restore historic inventory state", NexusDialogStyles.DARK_GRAY),
                p -> {
                    bridge.closeDialog(p);
                    p.performCommand("zn inv rollback " + p.getName());
                }
            ));
        }

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }

    private static boolean canUse(Player player, String action) {
        return player.hasPermission("zn.inventory." + action)
            || player.hasPermission("zn.admin")
            || player.hasPermission("zn.inventory.admin");
    }
}
