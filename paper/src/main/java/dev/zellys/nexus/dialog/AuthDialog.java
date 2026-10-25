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

public final class AuthDialog {
    private AuthDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Component title = Component.text(
            "Account Security",
            NexusDialogStyles.PASTEL_PURPLE,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text("Password management and multi-factor authentication.", NexusDialogStyles.SOFT_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
            "changepassword",
            Component.text("Change Password", NexusDialogStyles.PASTEL_PURPLE),
            Component.text("Update your login password", NexusDialogStyles.DARK_GRAY),
            p -> {
                bridge.closeDialog(p);
                p.sendMessage(Component.text("Use /zn auth changepassword <old> <new> to update your password"));
            }
        ));

        actions.add(new DialogButton(
            "totp",
            Component.text("Setup 2FA / TOTP", NexusDialogStyles.PASTEL_MINT),
            Component.text("Enable one-time password security", NexusDialogStyles.DARK_GRAY),
            p -> {
                bridge.closeDialog(p);
                p.performCommand("zn auth totp");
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
