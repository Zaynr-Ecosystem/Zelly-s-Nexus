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
                "status",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ANTIBOT_STATUS_BTN)), NexusDialogStyles.PASTEL_GOLD),
                Component.text(t.get(TranslationKey.DIALOG_ANTIBOT_STATUS_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn antibot status");
                }
        ));

        actions.add(new DialogButton(
                "blocked",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ANTIBOT_BLOCKED_TITLE)), NexusDialogStyles.SOFT_BLUE),
                Component.text(t.get(TranslationKey.DIALOG_ANTIBOT_BLOCKED_DESC, blocked), NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn antibot list");
                }
        ));

        actions.add(new DialogButton(
                "panic",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ANTIBOT_PANIC_TOGGLE, panic ? t.get(TranslationKey.STATE_ENABLED) : t.get(TranslationKey.STATE_DISABLED))),
                        panic ? NexusDialogStyles.PASTEL_CORAL : NexusDialogStyles.PASTEL_MINT),
                Component.text(t.get(TranslationKey.DIALOG_ANTIBOT_PANIC_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    if (service == null || !p.hasPermission("zn.antibot.admin")) {
                        show(plugin, p, backOrigin);
                        return;
                    }
                    Runnable toggle = () -> {
                        service.setPanic(!service.isPanic());
                        Messages.send(p, t, service.isPanic() ? TranslationKey.ANTIBOT_PANIC_ON : TranslationKey.ANTIBOT_PANIC_OFF);
                        show(plugin, p, backOrigin);
                    };
                    if (service.isPanic()) {
                        toggle.run();
                        return;
                    }
                    bridge.showConfirmation(p,
                            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ANTIBOT_TITLE)), NexusDialogStyles.PASTEL_CORAL, TextDecoration.BOLD),
                            List.of(Component.text(t.get(TranslationKey.DIALOG_ANTIBOT_PANIC_CONFIRM), NexusDialogStyles.SOFT_GRAY)),
                            new DialogButton("confirm_panic",
                                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ANTIBOT_PANIC_TOGGLE, t.get(TranslationKey.STATE_DISABLED))), NexusDialogStyles.PASTEL_CORAL),
                                    Component.text(t.get(TranslationKey.DIALOG_ANTIBOT_PANIC_DESC), NexusDialogStyles.DARK_GRAY),
                                    c -> toggle.run()),
                            DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, c -> show(plugin, c, backOrigin)));
                }
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, DialogNavigation.returning("antibot", p -> {
            if (backOrigin == DialogOrigin.ADMIN_MENU) {
                MenuOpener.openAdminMenu(plugin, p);
            } else if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        }));

        bridge.showMultiAction(player, title, dev.zellys.nexus.dialog.DialogChrome.framed(plugin.translator(), TranslationKey.DIALOG_ANTIBOT_TITLE, org.bukkit.Material.SHIELD, body), dev.zellys.nexus.dialog.DialogChrome.withSettings(plugin, player, "antibot", actions, () -> show(plugin, player, backOrigin)), exit, 2);
    }
}
