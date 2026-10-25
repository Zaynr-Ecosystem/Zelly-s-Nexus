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
import dev.zellys.nexus.menu.MenuModules;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class TeleportDialog {
    private TeleportDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Component title = Component.text(
            "Teleportation Hub",
            NexusDialogStyles.SOFT_BLUE,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text("Fast travel and location bookmarks.", NexusDialogStyles.SOFT_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();

        if (canUse(player, "spawn")) {
            actions.add(new DialogButton(
                "spawn",
                Component.text("Spawn", NexusDialogStyles.PASTEL_MINT),
                Component.text("Teleport to the world spawn point", NexusDialogStyles.DARK_GRAY),
                p -> run(bridge, p, "zn toolkit spawn")
            ));
        }

        if (canUse(player, "home")) {
            String home = MenuModules.enabled(plugin, "homes") ? "zn homes tp home" : "zn toolkit home";
            actions.add(new DialogButton(
                "home",
                Component.text("Primary Home", NexusDialogStyles.PASTEL_GOLD),
                Component.text("Teleport to your primary home", NexusDialogStyles.DARK_GRAY),
                p -> run(bridge, p, home)
            ));

            String homes = MenuModules.enabled(plugin, "homes") ? "zn homes list" : "zn toolkit homes";
            actions.add(new DialogButton(
                "homes",
                Component.text("List Homes", NexusDialogStyles.SOFT_BLUE),
                Component.text("View all registered home locations", NexusDialogStyles.DARK_GRAY),
                p -> run(bridge, p, homes)
            ));
        }

        if (canUse(player, "warp")) {
            String warps = MenuModules.enabled(plugin, "warps") ? "zn warps list" : "zn toolkit warps";
            actions.add(new DialogButton(
                "warps",
                Component.text("Server Warps", NexusDialogStyles.PASTEL_PURPLE),
                Component.text("View available public warps", NexusDialogStyles.DARK_GRAY),
                p -> run(bridge, p, warps)
            ));
        }

        if (canUse(player, "rtp")) {
            actions.add(new DialogButton(
                "rtp",
                Component.text("Random Teleport", NexusDialogStyles.PASTEL_CORAL),
                Component.text("Teleport to a safe random location in the wilderness", NexusDialogStyles.DARK_GRAY),
                p -> run(bridge, p, "zn toolkit rtp")
            ));
        }

        if (canUse(player, "back")) {
            actions.add(new DialogButton(
                "back",
                Component.text("Return to Last Location", NexusDialogStyles.SOFT_GRAY),
                Component.text("Teleport to your previous position before teleport or death", NexusDialogStyles.DARK_GRAY),
                p -> run(bridge, p, "zn toolkit back")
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
        return player.hasPermission("zn.teleport." + action)
            || player.hasPermission("zn.toolkit." + action)
            || player.hasPermission("zn.admin")
            || player.hasPermission("zn.toolkit.admin");
    }

    private static void run(DialogBridge bridge, Player player, String command) {
        bridge.closeDialog(player);
        player.performCommand(command);
    }
}
