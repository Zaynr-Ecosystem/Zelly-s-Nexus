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
import dev.zellys.nexus.antibot.AntibotModule;
import dev.zellys.nexus.antibot.AntibotService;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.menu.MenuOpener;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class AntibotDialog {
    private AntibotDialog() {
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
        AntibotService service = AntibotModule.getService();

        int rate = service != null ? service.connectionRate() : 0;
        int blocked = service != null ? service.blockedCount() : 0;
        boolean panic = service != null && service.isPanic();

        Component title = Component.text(
                NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ANTIBOT_TITLE)),
                NexusDialogStyles.PASTEL_CORAL,
                TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(
                        NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ANTIBOT_STATUS_BODY,
                                rate, blocked, panic ? t.get(TranslationKey.STATE_ENABLED) : t.get(TranslationKey.STATE_DISABLED))),
                        NexusDialogStyles.SOFT_GRAY
                ))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
                "panic",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ANTIBOT_PANIC_TOGGLE, panic ? t.get(TranslationKey.STATE_ENABLED) : t.get(TranslationKey.STATE_DISABLED))),
                        panic ? NexusDialogStyles.PASTEL_CORAL : NexusDialogStyles.PASTEL_MINT),
                Component.text("Emergency lock on new player connections", NexusDialogStyles.DARK_GRAY),
                p -> {
                    if (service != null && (p.hasPermission("zn.antibot.admin") || p.isOp())) {
                        service.setPanic(!service.isPanic());
                        p.sendMessage(Component.text(service.isPanic() ? t.get(TranslationKey.ANTIBOT_PANIC_ON) : t.get(TranslationKey.ANTIBOT_PANIC_OFF)));
                    }
                    show(plugin, p, backOrigin);
                }
        ));

        actions.add(new DialogButton(
                "blocked",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ANTIBOT_BLOCKED_TITLE)), NexusDialogStyles.SOFT_BLUE),
                Component.text("Currently blocked IP addresses (" + blocked + ")", NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn antibot list");
                }
        ));

        actions.add(new DialogButton(
                "status",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ANTIBOT_STATUS_BTN)), NexusDialogStyles.PASTEL_GOLD),
                Component.text("Inspect detailed connection and rate statistics", NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn antibot status");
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
