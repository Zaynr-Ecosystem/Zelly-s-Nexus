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

        actions.add(new DialogButton(
                "toggle",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TAB_TOGGLE_BTN, "Visible")), NexusDialogStyles.PASTEL_MINT),
                Component.text("Toggle player tablist display visibility", NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn tab toggle");
                    show(plugin, p, backOrigin);
                }
        ));

        if (player.hasPermission("zn.admin.reload") || player.hasPermission("zn.admin") || player.isOp()) {
            actions.add(new DialogButton(
                    "reload",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TAB_RELOAD_BTN)), NexusDialogStyles.PASTEL_GOLD),
                    Component.text("Rebuild tablist prefixes, headers and footers", NexusDialogStyles.DARK_GRAY),
                    p -> {
                        p.performCommand("zn tab reload");
                    }
            ));
        }

        actions.add(new DialogButton(
                "info",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_TAB_INFO_BTN)), NexusDialogStyles.SOFT_BLUE),
                Component.text("Display scoreboard teams and formatting", NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn tab info");
                }
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ADMIN_MENU) {
                MenuOpener.openAdminMenu(plugin, p, null);
            } else if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }
}
