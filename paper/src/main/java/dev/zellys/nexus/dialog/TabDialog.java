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
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.menu.MenuOpener;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class TabDialog {
    private TabDialog() {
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
        int teams = plugin.getServer().getScoreboardManager().getMainScoreboard().getTeams().size();
        int online = plugin.getServer().getOnlinePlayers().size();

        Component title = Component.text(
                NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TAB_TITLE)),
                NexusDialogStyles.SOFT_BLUE,
                TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(
                        NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TAB_STATUS_BODY, teams, online)),
                        NexusDialogStyles.SOFT_GRAY
                ))
        );

        List<DialogButton> actions = new ArrayList<>();
        boolean tabEnabled = plugin.tab() == null || !plugin.tab().isPlayerDisabled(player.getUniqueId());
        String stateText = tabEnabled ? t.get(TranslationKey.STATE_ENABLED) : t.get(TranslationKey.STATE_DISABLED);
        boolean cb = plugin.config() != null && plugin.config().colorblindDefault();

        actions.add(new DialogButton(
                "toggle",
                NexusDialogStyles.toggleButtonLabel(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TAB_TOGGLE_BTN, stateText)), tabEnabled, cb),
                Component.text(t.get(TranslationKey.DIALOG_TAB_TOGGLE_DESC), NexusDialogStyles.DARK_GRAY),
                p -> dev.zellys.nexus.thread.ThreadRouter.owner(plugin, p, () -> {
                    p.performCommand("zn tab toggle");
                    show(plugin, p, backOrigin);
                })
        ));

        if (dev.zellys.nexus.tab.HudService.sidebarSupported() && player.hasPermission(dev.zellys.nexus.tab.SidebarCommand.PERMISSION)) {
            actions.add(new DialogButton(
                    "sidebar",
                    Component.text(t.get(TranslationKey.HUD_SIDEBAR_BTN), NexusDialogStyles.PASTEL_MINT),
                    Component.text(t.get(TranslationKey.HUD_SIDEBAR_DESC), NexusDialogStyles.DARK_GRAY),
                    p -> {
                        p.performCommand("zn sidebar");
                        show(plugin, p, backOrigin);
                    }
            ));
        }

        if (player.hasPermission("zn.admin.reload") || player.hasPermission("zn.admin")) {
            actions.add(new DialogButton(
                    "reload",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TAB_RELOAD_BTN)), NexusDialogStyles.PASTEL_GOLD),
                    Component.text(t.get(TranslationKey.DIALOG_TAB_RELOAD_DESC), NexusDialogStyles.DARK_GRAY),
                    p -> {
                        p.performCommand("zn tab reload");
                    }
            ));
        }

        actions.add(new DialogButton(
                "info",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TAB_INFO_BTN)), NexusDialogStyles.SOFT_BLUE),
                Component.text(t.get(TranslationKey.DIALOG_TAB_INFO_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn tab info");
                }
        ));

        actions.add(new DialogButton(
                "placeholders",
                Component.text(t.get(TranslationKey.TAB_PLACEHOLDERS_BTN), NexusDialogStyles.SOFT_BLUE),
                Component.text(t.get(TranslationKey.TAB_PLACEHOLDERS_TIP, "/zn tab placeholders"), NexusDialogStyles.DARK_GRAY),
                p -> showPlaceholders(plugin, p, bridge, () -> show(plugin, p, backOrigin))
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ADMIN_MENU) {
                MenuOpener.openAdminMenu(plugin, p);
            } else if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, dev.zellys.nexus.dialog.DialogChrome.framed(plugin.translator(), TranslationKey.DIALOG_TAB_TITLE, org.bukkit.Material.NAME_TAG, body), dev.zellys.nexus.dialog.DialogChrome.withSettings(plugin, player, "tab", actions, () -> show(plugin, player, backOrigin)), exit, 2);
    }

    private static void showPlaceholders(ZellysNexus plugin, Player player, DialogBridge bridge, Runnable back) {
        Translator t = plugin.translator();
        List<DialogBodyEntry> body = new ArrayList<>();
        body.add(DialogBodyEntry.text(Component.text(t.get(TranslationKey.TAB_PLACEHOLDERS_HEADER), NexusDialogStyles.PASTEL_BLUE)));
        dev.zellys.nexus.tab.HudPlaceholders.help(t).forEach(line ->
                body.add(DialogBodyEntry.text(Component.text(line, NexusDialogStyles.SOFT_GRAY))));
        bridge.showMultiAction(player,
                Component.text(t.get(TranslationKey.TAB_PLACEHOLDERS_BTN), NexusDialogStyles.SOFT_BLUE, TextDecoration.BOLD),
                body, List.of(),
                DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, p -> back.run()), 1);
    }
}
