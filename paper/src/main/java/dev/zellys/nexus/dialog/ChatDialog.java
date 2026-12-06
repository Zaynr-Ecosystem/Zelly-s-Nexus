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

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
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
            plugin.translator().get(TranslationKey.MODULE_CHAT_TITLE),
            NexusDialogStyles.PASTEL_GOLD,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text(plugin.translator().get(TranslationKey.MODULE_CHAT_DESC), NexusDialogStyles.SOFT_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
            "toggle",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_CHAT_TOGGLE_BTN), NexusDialogStyles.SOFT_BLUE),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_CHAT_TOGGLE_DESC), NexusDialogStyles.DARK_GRAY),
            p -> {
                p.performCommand("zn chat toggle");
                show(plugin, p, backOrigin);
            }
        ));

        if (player.hasPermission("zn.chat.shout")) {
            actions.add(new DialogButton(
                "shout",
                Component.text(plugin.translator().get(TranslationKey.DIALOG_CHAT_SHOUT_BTN), NexusDialogStyles.PASTEL_GOLD),
                Component.text(plugin.translator().get(TranslationKey.DIALOG_CHAT_SHOUT_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn chat shout");
                    show(plugin, p, backOrigin);
                }
            ));
        }

        actions.add(new DialogButton(
            "mentions",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_CHAT_MENTIONS_BTN), NexusDialogStyles.PASTEL_MINT),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_CHAT_MENTIONS_DESC), NexusDialogStyles.DARK_GRAY),
            p -> {
                p.performCommand("zn chat mentions");
                show(plugin, p, backOrigin);
            }
        ));

        if (MenuModules.enabled(plugin, "toolkit")) {
            actions.add(new DialogButton(
                "msgtoggle",
                Component.text(plugin.translator().get(TranslationKey.DIALOG_CHAT_MSGS_BTN), NexusDialogStyles.PASTEL_PURPLE),
                Component.text(plugin.translator().get(TranslationKey.DIALOG_CHAT_MSGS_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn toolkit msgtoggle");
                    show(plugin, p, backOrigin);
                }
            ));

            if (canUseToolkit(player, "socialspy")) {
                actions.add(new DialogButton(
                    "socialspy",
                    Component.text(plugin.translator().get(TranslationKey.DIALOG_CHAT_SPY_BTN), NexusDialogStyles.PASTEL_CORAL),
                    Component.text(plugin.translator().get(TranslationKey.DIALOG_CHAT_SPY_DESC), NexusDialogStyles.DARK_GRAY),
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

        bridge.showMultiAction(player, title, dev.zellys.nexus.dialog.DialogChrome.framed(plugin.translator(), TranslationKey.MODULE_CHAT_TITLE, org.bukkit.Material.WRITABLE_BOOK, body), dev.zellys.nexus.dialog.DialogChrome.withSettings(plugin, player, "chat", actions, () -> show(plugin, player, backOrigin)), exit, 2);
    }

    private static boolean canUseToolkit(Player player, String action) {
        return player.hasPermission("zn.toolkit." + action)
            || player.hasPermission("zn.toolkit.mod")
            || player.hasPermission("zn.admin")
            || player.hasPermission("zn.toolkit.admin");
    }
}
