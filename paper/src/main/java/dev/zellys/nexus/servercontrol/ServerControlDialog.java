/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.servercontrol;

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
                "stop",
                Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_STOP), NexusDialogStyles.PASTEL_CORAL),
                Component.text("Begin shutdown countdown (" + service.defaultDelaySeconds() + "s)", NexusDialogStyles.DARK_GRAY),
                p -> {
                    boolean started = service.startCountdown(false, service.defaultDelaySeconds(), "Manual shutdown", p);
                    if (!started) {
                        p.sendMessage(t.get(TranslationKey.SERVERCONTROL_ALREADY_ACTIVE, service.remainingSeconds()));
                    }
                    show(plugin, p, service, origin);
                }
        ));

        actions.add(new DialogButton(
                "restart",
                Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_RESTART), NexusDialogStyles.PASTEL_MINT),
                Component.text("Begin restart countdown (" + service.defaultDelaySeconds() + "s)", NexusDialogStyles.DARK_GRAY),
                p -> {
                    boolean started = service.startCountdown(true, service.defaultDelaySeconds(), "Manual restart", p);
                    if (!started) {
                        p.sendMessage(t.get(TranslationKey.SERVERCONTROL_ALREADY_ACTIVE, service.remainingSeconds()));
                    }
                    show(plugin, p, service, origin);
                }
        ));

        actions.add(new DialogButton(
                "cancel",
                Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_CANCEL), NexusDialogStyles.PASTEL_GOLD),
                Component.text("Cancel any active stop or restart", NexusDialogStyles.DARK_GRAY),
                p -> {
                    boolean cancelled = service.cancelCountdown();
                    if (!cancelled) {
                        p.sendMessage(t.get(TranslationKey.SERVERCONTROL_NO_COUNTDOWN));
                    }
                    show(plugin, p, service, origin);
                }
        ));

        actions.add(new DialogButton(
                "immediate",
                Component.text(t.get(TranslationKey.SERVERCONTROL_BTN_IMMEDIATE_STOP), NexusDialogStyles.PASTEL_CORAL),
                Component.text("Stop server immediately without countdown", NexusDialogStyles.DARK_GRAY),
                p -> {
                    bridge.closeDialog(p);
                    service.executeStop("Immediate manual stop");
                }
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, origin, bridge::closeDialog);
        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }
}
