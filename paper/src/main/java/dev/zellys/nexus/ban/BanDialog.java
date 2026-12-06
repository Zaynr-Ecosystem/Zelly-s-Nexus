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
package dev.zellys.nexus.ban;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.AdminMenuDialog;
import dev.zellys.nexus.dialog.ConfigValueDialog;
import dev.zellys.nexus.dialog.DialogBodyEntry;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogNavigation;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.DialogUnavailable;
import dev.zellys.nexus.dialog.NexusDialogStyles;
import dev.zellys.nexus.dialog.UserMenuDialog;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class BanDialog {
    private BanDialog() {
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player) {
        show(plugin, player, DialogOrigin.NONE);
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        BanService service = plugin.bans();
        int activeCount = service != null ? service.activeBans().size() : 0;

        Component title = Component.text(
            NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_BAN_TITLE)),
            NexusDialogStyles.PASTEL_CORAL,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text(
                NexusDialogStyles.stripColor(t.get(TranslationKey.BAN_LIST_HEADER, activeCount)),
                NexusDialogStyles.SOFT_GRAY
            ))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
            "perm_ban",
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_BAN_PERM)), NexusDialogStyles.PASTEL_CORAL),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_BAN_PERM_TIP)), NexusDialogStyles.DARK_GRAY),
            p -> ConfigValueDialog.openText(
                plugin,
                p,
                "ban_target",
                NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_BAN_PERM)),
                "",
                val -> val == null || val.isBlank() ? NexusDialogStyles.stripColor(t.get(TranslationKey.TOOLKIT_USAGE_TARGET, "ban <player> [reason]")) : null,
                dev.zellys.nexus.dialog.DialogActionGuard.onceInput(p.getUniqueId(), "ban:perm", val -> {
                    p.performCommand("zn ban " + val.trim());
                    show(plugin, p, backOrigin);
                }),
                () -> show(plugin, p, backOrigin)
            )
        ));

        actions.add(new DialogButton(
            "suspend_player",
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_BAN_SUSPEND)), NexusDialogStyles.PASTEL_GOLD),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_BAN_SUSPEND_TIP)), NexusDialogStyles.DARK_GRAY),
            p -> ConfigValueDialog.openText(
                plugin,
                p,
                "suspend_target",
                NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_BAN_SUSPEND)),
                "",
                val -> val == null || val.isBlank() ? NexusDialogStyles.stripColor(t.get(TranslationKey.TOOLKIT_USAGE_TARGET, "suspend <player> [duration] [reason]")) : null,
                dev.zellys.nexus.dialog.DialogActionGuard.onceInput(p.getUniqueId(), "ban:suspend", val -> {
                    p.performCommand("zn toolkit suspend " + val.trim());
                    show(plugin, p, backOrigin);
                }),
                () -> show(plugin, p, backOrigin)
            )
        ));

        actions.add(new DialogButton(
            "unban_player",
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_BAN_UNBAN)), NexusDialogStyles.PASTEL_MINT),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_BAN_UNBAN_TIP)), NexusDialogStyles.DARK_GRAY),
            p -> ConfigValueDialog.openText(
                plugin,
                p,
                "unban_target",
                NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_BAN_UNBAN)),
                "",
                val -> val == null || val.isBlank() ? NexusDialogStyles.stripColor(t.get(TranslationKey.TOOLKIT_USAGE_TARGET, "unban <player>")) : null,
                dev.zellys.nexus.dialog.DialogActionGuard.onceInput(p.getUniqueId(), "ban:unban", val -> {
                    p.performCommand("zn toolkit unban " + val.trim());
                    show(plugin, p, backOrigin);
                }),
                () -> show(plugin, p, backOrigin)
            )
        ));

        actions.add(new DialogButton(
            "ban_list",
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_BAN_LIST)), NexusDialogStyles.SOFT_BLUE),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_BAN_LIST_TIP)), NexusDialogStyles.DARK_GRAY),
            p -> {
                if (service != null) {
                    service.listBans(p);
                }
                show(plugin, p, backOrigin);
            }
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ADMIN_MENU) {
                AdminMenuDialog.show(plugin, p, DialogOrigin.ROOT_MENU);
            } else if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });

        actions.removeIf(button -> !dev.zellys.nexus.dialog.ToolkitDialog.canUse(player, actionFor(button.id())));
        bridge.showMultiAction(player, title, dev.zellys.nexus.dialog.DialogChrome.framed(plugin.translator(), TranslationKey.MENU_BAN_TITLE, org.bukkit.Material.BARRIER, body), dev.zellys.nexus.dialog.DialogChrome.withSettings(plugin, player, "ban", actions, () -> show(plugin, player, backOrigin)), exit, 2);
    }

    static String actionFor(String buttonId) {
        return switch (buttonId) {
            case "suspend_player" -> "suspend";
            case "unban_player" -> "unban";
            default -> "ban";
        };
    }
}
