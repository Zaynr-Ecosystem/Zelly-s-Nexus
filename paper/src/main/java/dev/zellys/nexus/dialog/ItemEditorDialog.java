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

public final class ItemEditorDialog {
    private ItemEditorDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player) {
        show(plugin, player, DialogOrigin.NONE);
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Component title = Component.text(
            "Item Editor",
            NexusDialogStyles.PASTEL_GOLD,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text("Modify held item name, lore, enchantments and flags.", NexusDialogStyles.SOFT_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
            "name",
            Component.text("Rename Item", NexusDialogStyles.PASTEL_GOLD),
            Component.text("Set custom display name for held item", NexusDialogStyles.DARK_GRAY),
            p -> {
                bridge.closeDialog(p);
                p.sendMessage(Component.text("Use /zn itemedit name <display name> to rename"));
            }
        ));

        actions.add(new DialogButton(
            "lore",
            Component.text("Add Lore Line", NexusDialogStyles.SOFT_BLUE),
            Component.text("Append custom lore line to held item", NexusDialogStyles.DARK_GRAY),
            p -> {
                bridge.closeDialog(p);
                p.sendMessage(Component.text("Use /zn itemedit lore add <text> to append lore"));
            }
        ));

        actions.add(new DialogButton(
            "enchant",
            Component.text("Enchant Item", NexusDialogStyles.PASTEL_PURPLE),
            Component.text("Apply custom enchantments", NexusDialogStyles.DARK_GRAY),
            p -> {
                bridge.closeDialog(p);
                p.sendMessage(Component.text("Use /zn itemedit enchant <type> <level>"));
            }
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }
}
