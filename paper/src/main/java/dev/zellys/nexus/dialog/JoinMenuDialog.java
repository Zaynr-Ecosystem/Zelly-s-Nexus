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

import dev.zellys.nexus.common.translation.Tone;

import dev.zellys.nexus.text.Messages;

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
                Component.text(t.get(TranslationKey.MENU_JOIN_UNIQUE_TIP), NexusDialogStyles.DARK_GRAY),
                p -> Messages.send(p, t, TranslationKey.MENU_JOIN_UNIQUE, uniqueJoins)
        ));

        actions.add(new DialogButton(
                "channels",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_JOIN_CHANNELS_BTN)), NexusDialogStyles.SOFT_BLUE),
                Component.text(channelStatus, NexusDialogStyles.DARK_GRAY),
                p -> p.sendMessage(Messages.raw(t.get(TranslationKey.MENU_JOIN_CHANNELS) + ": " + channelStatus, Tone.INFO))
        ));

        actions.add(new DialogButton(
                "test",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_JOIN_TEST_BTN)), NexusDialogStyles.PASTEL_GOLD),
                Component.text(t.get(TranslationKey.MENU_JOIN_TEST_TIP), NexusDialogStyles.DARK_GRAY),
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
                MenuOpener.openAdminMenu(plugin, p);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, dev.zellys.nexus.dialog.DialogChrome.framed(plugin.translator(), TranslationKey.DIALOG_JOIN_TITLE, org.bukkit.Material.OAK_DOOR, body), dev.zellys.nexus.dialog.DialogChrome.withSettings(plugin, player, "join", actions, () -> show(plugin, player, backOrigin)), exit, 2);
    }
}
