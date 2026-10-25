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

public final class ToolkitDialog {
    private ToolkitDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Component title = Component.text(
            "Toolkit Operations",
            NexusDialogStyles.SOFT_BLUE,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text("Essential utility and gameplay actions.", NexusDialogStyles.SOFT_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();

        if (canUse(player, "heal")) {
            actions.add(new DialogButton(
                "heal",
                Component.text("Heal", NexusDialogStyles.PASTEL_MINT),
                Component.text("Restore health and extinguish fire", NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn toolkit heal");
                    show(plugin, p, backOrigin);
                }
            ));
        }

        if (canUse(player, "feed")) {
            actions.add(new DialogButton(
                "feed",
                Component.text("Feed", NexusDialogStyles.PASTEL_GOLD),
                Component.text("Restore food and saturation level", NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn toolkit feed");
                    show(plugin, p, backOrigin);
                }
            ));
        }

        if (canUse(player, "fly")) {
            actions.add(new DialogButton(
                "fly",
                Component.text("Toggle Flight", NexusDialogStyles.PASTEL_BLUE),
                Component.text("Enable or disable flight mode", NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn toolkit fly");
                    show(plugin, p, backOrigin);
                }
            ));
        }

        if (canUse(player, "god")) {
            actions.add(new DialogButton(
                "god",
                Component.text("God Mode", NexusDialogStyles.PASTEL_CORAL),
                Component.text("Toggle invulnerability", NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn toolkit god");
                    show(plugin, p, backOrigin);
                }
            ));
        }

        if (canUse(player, "workbench")) {
            actions.add(new DialogButton(
                "workbench",
                Component.text("Virtual Workbench", NexusDialogStyles.SOFT_BLUE),
                Component.text("Open a crafting table interface", NexusDialogStyles.DARK_GRAY),
                p -> {
                    bridge.closeDialog(p);
                    p.performCommand("zn toolkit workbench");
                }
            ));
        }

        if (canUse(player, "enderchest")) {
            actions.add(new DialogButton(
                "enderchest",
                Component.text("Ender Chest", NexusDialogStyles.PASTEL_PURPLE),
                Component.text("Open your personal ender chest", NexusDialogStyles.DARK_GRAY),
                p -> {
                    bridge.closeDialog(p);
                    p.performCommand("zn toolkit enderchest");
                }
            ));
        }

        if (canUse(player, "prank")) {
            actions.add(new DialogButton(
                "prank",
                Component.text("Pranks", NexusDialogStyles.PASTEL_CORAL),
                Component.text("Execute pranks and interactive menus", NexusDialogStyles.DARK_GRAY),
                p -> PrankDialog.show(plugin, p, backOrigin)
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
        return player.hasPermission("zn.toolkit." + action)
            || player.hasPermission("zn.admin")
            || player.hasPermission("zn.toolkit.admin");
    }
}
