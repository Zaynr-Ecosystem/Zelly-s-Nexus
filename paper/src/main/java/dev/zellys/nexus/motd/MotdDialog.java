/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.motd;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogBodyEntry;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogNavigation;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.DialogTextField;
import dev.zellys.nexus.dialog.NexusDialogStyles;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class MotdDialog {
    private MotdDialog() {
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull MotdService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.MOTD_DIALOG_TITLE), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);

        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.MOTD_DIALOG_BODY), NexusDialogStyles.SOFT_GRAY)),
                DialogBodyEntry.text(Component.text("L1: " + truncate(service.line1(), 40), NexusDialogStyles.PASTEL_GOLD)),
                DialogBodyEntry.text(Component.text("L2: " + truncate(service.line2(), 40), NexusDialogStyles.SOFT_BLUE)),
                DialogBodyEntry.text(Component.text("Creator: https://mctools.org/motd-creator", NexusDialogStyles.DARK_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
                "line1",
                Component.text(t.get(TranslationKey.MOTD_BTN_EDIT_LINE1), NexusDialogStyles.PASTEL_GOLD),
                Component.text("Modify line 1 text or paste from mctools.org", NexusDialogStyles.DARK_GRAY),
                p -> showLineInput(plugin, p, service, 1, origin)
        ));

        actions.add(new DialogButton(
                "line2",
                Component.text(t.get(TranslationKey.MOTD_BTN_EDIT_LINE2), NexusDialogStyles.PASTEL_GOLD),
                Component.text("Modify line 2 text or paste from mctools.org", NexusDialogStyles.DARK_GRAY),
                p -> showLineInput(plugin, p, service, 2, origin)
        ));

        actions.add(new DialogButton(
                "presets",
                Component.text(t.get(TranslationKey.MOTD_BTN_PRESETS), NexusDialogStyles.PASTEL_MINT),
                Component.text("Apply built-in MOTD presets", NexusDialogStyles.DARK_GRAY),
                p -> {
                    if (!service.presets().isEmpty()) {
                        String name = service.presets().keySet().iterator().next();
                        service.applyPreset(name);
                        p.sendMessage(t.get(TranslationKey.MOTD_PRESET_APPLIED, name));
                    }
                    show(plugin, p, service, origin);
                }
        ));

        actions.add(new DialogButton(
                "preview",
                Component.text(t.get(TranslationKey.MOTD_BTN_PREVIEW), NexusDialogStyles.SOFT_BLUE),
                Component.text("Print live MOTD preview in chat", NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.sendMessage(Component.text(t.get(TranslationKey.MOTD_PREVIEW_HEADER)));
                    p.sendMessage(service.buildMotdComponent());
                    p.sendMessage(Component.text(t.get(TranslationKey.MOTD_MCTOOLS_LINK)));
                    show(plugin, p, service, origin);
                }
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, origin, bridge::closeDialog);
        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }

    public static void showLineInput(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull MotdService service, int lineIndex, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            player.sendMessage(plugin.translator().get(TranslationKey.CMD_USAGE, "/zn motd setline " + lineIndex + " <text>"));
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(lineIndex == 1 ? TranslationKey.MOTD_BTN_EDIT_LINE1 : TranslationKey.MOTD_BTN_EDIT_LINE2), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text("Paste or type MOTD text (MiniMessage or & codes accepted):", NexusDialogStyles.SOFT_GRAY))
        );

        String current = lineIndex == 1 ? service.line1() : service.line2();
        DialogTextField field = new DialogTextField("motd_line", Component.text("MOTD Line " + lineIndex), current, 128, DialogTextField.DEFAULT_WIDTH, DialogTextField.DEFAULT_CONFIRM);

        bridge.showValueInput(player, title, body, field, input -> {
            if (input != null) {
                if (lineIndex == 1) {
                    service.setLine1(input.trim());
                    player.sendMessage(t.get(TranslationKey.MOTD_LINE1_UPDATED));
                } else {
                    service.setLine2(input.trim());
                    player.sendMessage(t.get(TranslationKey.MOTD_LINE2_UPDATED));
                }
            }
            show(plugin, player, service, origin);
        }, new DialogButton("back", Component.text(t.get(TranslationKey.DIALOG_BACK)), null, p -> show(plugin, p, service, origin)));
    }

    private static String truncate(String text, int max) {
        if (text == null) return "";
        return text.length() > max ? text.substring(0, max) + "..." : text;
    }
}
