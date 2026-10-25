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

public final class ChatDialog {
    private ChatDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Component title = Component.text(
            "Chat Settings",
            NexusDialogStyles.PASTEL_GOLD,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text("Private messaging preferences and channel controls.", NexusDialogStyles.SOFT_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
            "toggle",
            Component.text("Toggle Chat Visibility", NexusDialogStyles.SOFT_BLUE),
            Component.text("Show or hide the public chat", NexusDialogStyles.DARK_GRAY),
            p -> {
                p.performCommand("zn chat toggle");
                show(plugin, p, backOrigin);
            }
        ));

        if (player.hasPermission("zn.chat.shout")) {
            actions.add(new DialogButton(
                "shout",
                Component.text("Toggle Shout", NexusDialogStyles.PASTEL_GOLD),
                Component.text("Send your messages through the shout channel", NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn chat shout");
                    show(plugin, p, backOrigin);
                }
            ));
        }

        actions.add(new DialogButton(
            "mentions",
            Component.text("Toggle Mentions", NexusDialogStyles.PASTEL_MINT),
            Component.text("Enable or disable mention notifications", NexusDialogStyles.DARK_GRAY),
            p -> {
                p.performCommand("zn chat mentions");
                show(plugin, p, backOrigin);
            }
        ));

        if (MenuModules.enabled(plugin, "toolkit")) {
            actions.add(new DialogButton(
                "msgtoggle",
                Component.text("Toggle Private Messages", NexusDialogStyles.PASTEL_PURPLE),
                Component.text("Allow or block direct messages from other players", NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn toolkit msgtoggle");
                    show(plugin, p, backOrigin);
                }
            ));

            if (canUseToolkit(player, "socialspy")) {
                actions.add(new DialogButton(
                    "socialspy",
                    Component.text("Toggle Social Spy", NexusDialogStyles.PASTEL_CORAL),
                    Component.text("Monitor private message exchanges across the server", NexusDialogStyles.DARK_GRAY),
                    p -> {
                        p.performCommand("zn toolkit socialspy");
                        show(plugin, p, backOrigin);
                    }
                ));
            }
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

    private static boolean canUseToolkit(Player player, String action) {
        return player.hasPermission("zn.toolkit." + action)
            || player.hasPermission("zn.toolkit.mod")
            || player.hasPermission("zn.admin")
            || player.hasPermission("zn.toolkit.admin");
    }
}
