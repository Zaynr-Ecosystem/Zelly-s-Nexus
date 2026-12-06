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
package dev.zellys.nexus.servercontrol;

import dev.zellys.nexus.text.Messages;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogBodyEntry;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogNavigation;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.NexusDialogStyles;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class ServerControlDialog {
    private ServerControlDialog() {
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull ServerControlService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.SERVERCONTROL_DIALOG_TITLE), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);

        String statusText = service.isCountdownActive()
                ? t.get(TranslationKey.SERVERCONTROL_STATUS, service.state().name(), service.remainingSeconds())
                : t.get(TranslationKey.SERVERCONTROL_STATUS_IDLE);

        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.SERVERCONTROL_DIALOG_BODY), NexusDialogStyles.SOFT_GRAY)),
                DialogBodyEntry.text(Component.text(statusText, NexusDialogStyles.PASTEL_GOLD))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
                "cancel",
                Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_CANCEL), NexusDialogStyles.PASTEL_GOLD),
                Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_CANCEL_DESC), NexusDialogStyles.DARK_GRAY),
                dev.zellys.nexus.dialog.DialogActionGuard.onceClick("servercontrol:cancel", p -> {
                    boolean cancelled = service.cancelCountdown();
                    if (!cancelled) {
                        Messages.send(p, t, TranslationKey.SERVERCONTROL_NO_COUNTDOWN);
                    }
                    show(plugin, p, service, origin);
                })
        ));

        actions.add(new DialogButton(
                "restart",
                Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_RESTART), NexusDialogStyles.PASTEL_MINT),
                Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_RESTART_DESC, service.defaultDelaySeconds()), NexusDialogStyles.DARK_GRAY),
                p -> bridge.showConfirmation(p,
                        Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_RESTART), NexusDialogStyles.PASTEL_CORAL),
                        List.of(Component.text(t.get(TranslationKey.SERVERCONTROL_RESTART_CONFIRM, service.defaultDelaySeconds()), NexusDialogStyles.SOFT_GRAY)),
                        new DialogButton("confirm_restart",
                                Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_RESTART), NexusDialogStyles.PASTEL_CORAL),
                                Component.text(t.get(TranslationKey.DIALOG_CONFIRM_IRREVERSIBLE), NexusDialogStyles.DARK_GRAY),
                                dev.zellys.nexus.dialog.DialogActionGuard.onceClick("servercontrol:restart", c -> {
                    boolean started = service.startCountdown(true, service.defaultDelaySeconds(), t.get(TranslationKey.SERVERCONTROL_REASON_MANUAL_RESTART), c);
                    if (!started) {
                        Messages.send(c, t, TranslationKey.SERVERCONTROL_ALREADY_ACTIVE, service.remainingSeconds());
                    }
                    show(plugin, c, service, origin);
                                })),
                        DialogNavigation.backButton(plugin, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU, c -> show(plugin, c, service, origin)))
        ));

        actions.add(new DialogButton(
                "stop",
                Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_STOP), NexusDialogStyles.PASTEL_CORAL),
                Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_STOP_DESC, service.defaultDelaySeconds()), NexusDialogStyles.DARK_GRAY),
                p -> bridge.showConfirmation(p,
                        Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_STOP), NexusDialogStyles.PASTEL_CORAL),
                        List.of(Component.text(t.get(TranslationKey.SERVERCONTROL_STOP_CONFIRM, service.defaultDelaySeconds()), NexusDialogStyles.SOFT_GRAY)),
                        new DialogButton("confirm_stop",
                                Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_STOP), NexusDialogStyles.PASTEL_CORAL),
                                Component.text(t.get(TranslationKey.DIALOG_CONFIRM_IRREVERSIBLE), NexusDialogStyles.DARK_GRAY),
                                dev.zellys.nexus.dialog.DialogActionGuard.onceClick("servercontrol:stop", c -> {
                    boolean started = service.startCountdown(false, service.defaultDelaySeconds(), t.get(TranslationKey.SERVERCONTROL_REASON_MANUAL_STOP), c);
                    if (!started) {
                        Messages.send(c, t, TranslationKey.SERVERCONTROL_ALREADY_ACTIVE, service.remainingSeconds());
                    }
                    show(plugin, c, service, origin);
                                })),
                        DialogNavigation.backButton(plugin, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU, c -> show(plugin, c, service, origin)))
        ));

        actions.add(new DialogButton(
                "immediate",
                Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_IMMEDIATE_STOP), NexusDialogStyles.PASTEL_CORAL),
                Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_IMMEDIATE_DESC), NexusDialogStyles.DARK_GRAY),
                p -> bridge.showConfirmation(p,
                        Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_IMMEDIATE_STOP), NexusDialogStyles.PASTEL_CORAL),
                        List.of(Component.text(t.get(TranslationKey.SERVERCONTROL_IMMEDIATE_CONFIRM), NexusDialogStyles.SOFT_GRAY)),
                        new DialogButton("confirm_immediate",
                                Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_IMMEDIATE_STOP), NexusDialogStyles.PASTEL_CORAL),
                                Component.text(t.get(TranslationKey.DIALOG_CONFIRM_IRREVERSIBLE), NexusDialogStyles.DARK_GRAY),
                                dev.zellys.nexus.dialog.DialogActionGuard.onceClick("servercontrol:immediate", c -> {
                                    bridge.closeDialog(c);
                                    service.executeStop(t.get(TranslationKey.SERVERCONTROL_REASON_IMMEDIATE_STOP));
                                })),
                        DialogNavigation.backButton(plugin, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU, c -> show(plugin, c, service, origin)))
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, origin, bridge::closeDialog);
        bridge.showMultiAction(player, title, dev.zellys.nexus.dialog.DialogChrome.framed(plugin.translator(), TranslationKey.SERVERCONTROL_DIALOG_TITLE, org.bukkit.Material.LEVER, body), dev.zellys.nexus.dialog.DialogChrome.withSettings(plugin, player, "servercontrol", actions, () -> show(plugin, player, service, origin)), exit, 2);
    }
}
