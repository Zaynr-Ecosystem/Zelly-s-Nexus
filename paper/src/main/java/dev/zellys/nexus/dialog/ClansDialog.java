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

public final class ClansDialog {
    private ClansDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Component title = Component.text(
            "Clans & Alliances",
            NexusDialogStyles.PASTEL_MINT,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text("Clan management, allies and friendly fire settings.", NexusDialogStyles.SOFT_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
            "roster",
            Component.text("Clan Roster", NexusDialogStyles.PASTEL_MINT),
            Component.text("View your clan status and roster", NexusDialogStyles.DARK_GRAY),
            p -> {
                bridge.closeDialog(p);
                p.performCommand("zn clans roster");
            }
        ));

        actions.add(new DialogButton(
            "create",
            Component.text("Create Clan", NexusDialogStyles.PASTEL_GOLD),
            Component.text("Form a new clan", NexusDialogStyles.DARK_GRAY),
            p -> {
                bridge.closeDialog(p);
                p.sendMessage(Component.text("Type /zn clans create <name> to establish a clan"));
            }
        ));

        actions.add(new DialogButton(
            "members",
            Component.text("Member List", NexusDialogStyles.SOFT_BLUE),
            Component.text("Show all clan members", NexusDialogStyles.DARK_GRAY),
            p -> {
                bridge.closeDialog(p);
                p.performCommand("zn clans list");
            }
        ));

        actions.add(new DialogButton(
            "friendly_fire",
            Component.text("Toggle Clan Friendly Fire", NexusDialogStyles.PASTEL_CORAL),
            Component.text("Enable or disable friendly fire within the clan", NexusDialogStyles.DARK_GRAY),
            p -> {
                p.performCommand("zn clans ff");
                show(plugin, p, backOrigin);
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
