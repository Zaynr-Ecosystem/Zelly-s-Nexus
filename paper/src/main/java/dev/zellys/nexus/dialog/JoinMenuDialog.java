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
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.menu.MenuOpener;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class JoinMenuDialog {
    private JoinMenuDialog() {
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player) {
        show(plugin, player, DialogOrigin.NONE);
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(
                NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_JOIN_TITLE)),
                NexusDialogStyles.PASTEL_BLUE,
                TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(
                        NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_JOIN_BODY)),
                        NexusDialogStyles.SOFT_GRAY
                ))
        );

        int uniqueJoins = plugin.join() != null ? plugin.join().stats().count() : 0;
        boolean chatEnabled = plugin.config() != null && plugin.config().join().chat().enabled();
        boolean titleEnabled = plugin.config() != null && plugin.config().join().title().enabled();
        String channelStatus = "Chat: " + (chatEnabled ? "ON" : "OFF") + " | Title: " + (titleEnabled ? "ON" : "OFF");

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
                "unique",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_JOIN_UNIQUE_BTN, uniqueJoins)), NexusDialogStyles.PASTEL_MINT),
                Component.text("Unique player joins recorded on this server", NexusDialogStyles.DARK_GRAY),
                p -> p.sendMessage(Component.text(t.get(TranslationKey.MENU_JOIN_UNIQUE, uniqueJoins)))
        ));

        actions.add(new DialogButton(
                "channels",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_JOIN_CHANNELS_BTN)), NexusDialogStyles.SOFT_BLUE),
                Component.text(channelStatus, NexusDialogStyles.DARK_GRAY),
                p -> p.sendMessage(Component.text(t.get(TranslationKey.MENU_JOIN_CHANNELS) + ": " + channelStatus))
        ));

        actions.add(new DialogButton(
                "test",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_JOIN_TEST_BTN)), NexusDialogStyles.PASTEL_GOLD),
                Component.text("Simulate and preview join sequence", NexusDialogStyles.DARK_GRAY),
                p -> {
                    bridge.closeDialog(p);
                    if (plugin.join() != null) {
                        plugin.join().handleJoin(p);
                    }
                }
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else if (backOrigin == DialogOrigin.ADMIN_MENU) {
                MenuOpener.openAdminMenu(plugin, p, null);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }
}
