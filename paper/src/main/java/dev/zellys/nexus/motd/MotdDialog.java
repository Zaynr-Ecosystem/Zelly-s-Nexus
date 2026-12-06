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
package dev.zellys.nexus.motd;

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
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.MOTD_MCTOOLS_LINK), NexusDialogStyles.DARK_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
                "line1",
                Component.text(t.get(TranslationKey.MOTD_BTN_EDIT_LINE1), NexusDialogStyles.PASTEL_GOLD),
                Component.text(t.get(TranslationKey.MOTD_INPUT_LINE1), NexusDialogStyles.DARK_GRAY),
                p -> showLineInput(plugin, p, service, 1, origin)
        ));

        actions.add(new DialogButton(
                "line2",
                Component.text(t.get(TranslationKey.MOTD_BTN_EDIT_LINE2), NexusDialogStyles.PASTEL_GOLD),
                Component.text(t.get(TranslationKey.MOTD_INPUT_LINE2), NexusDialogStyles.DARK_GRAY),
                p -> showLineInput(plugin, p, service, 2, origin)
        ));

        actions.add(new DialogButton(
                "presets",
                Component.text(t.get(TranslationKey.MOTD_BTN_PRESETS), NexusDialogStyles.PASTEL_MINT),
                Component.text(t.get(TranslationKey.MOTD_BTN_PRESETS_DESC), NexusDialogStyles.DARK_GRAY),
                p -> showPresets(plugin, p, service, origin)
        ));

        actions.add(new DialogButton(
                "icon",
                Component.text(t.get(TranslationKey.MOTD_BTN_ICON), NexusDialogStyles.PASTEL_GOLD),
                Component.text(t.get(TranslationKey.MOTD_BTN_ICON_DESC), NexusDialogStyles.DARK_GRAY),
                p -> showIcons(plugin, p, service, origin)
        ));

        actions.add(new DialogButton(
                "preview",
                Component.text(t.get(TranslationKey.MOTD_BTN_PREVIEW), NexusDialogStyles.SOFT_BLUE),
                Component.text(t.get(TranslationKey.MOTD_PREVIEW_HEADER), NexusDialogStyles.DARK_GRAY),
                p -> {
                    Messages.send(p, t, TranslationKey.MOTD_PREVIEW_HEADER);
                    p.sendMessage(service.buildMotdComponent());
                    Messages.send(p, t, TranslationKey.MOTD_MCTOOLS_LINK);
                    show(plugin, p, service, origin);
                }
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, origin, bridge::closeDialog);
        bridge.showMultiAction(player, title, dev.zellys.nexus.dialog.DialogChrome.framed(plugin.translator(), TranslationKey.MOTD_DIALOG_TITLE, org.bukkit.Material.OAK_SIGN, body), dev.zellys.nexus.dialog.DialogChrome.withSettings(plugin, player, "motd", actions, () -> show(plugin, player, service, origin)), exit, 2);
    }

    public static void showPresets(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull MotdService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        if (service.presets().isEmpty()) {
            Messages.send(player, t, TranslationKey.MOTD_PRESETS_EMPTY);
            show(plugin, player, service, origin);
            return;
        }

        Component title = Component.text(t.get(TranslationKey.MOTD_BTN_PRESETS), NexusDialogStyles.PASTEL_MINT, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.MOTD_BTN_PRESETS_DESC), NexusDialogStyles.SOFT_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();
        for (String name : service.presets().keySet()) {
            MotdService.Preset preset = service.presets().get(name);
            actions.add(new DialogButton(
                    "preset_" + name,
                    Component.text(name, NexusDialogStyles.PASTEL_MINT),
                    Component.text(truncate(preset.line1(), 32), NexusDialogStyles.DARK_GRAY),
                    p -> {
                        service.applyPreset(name);
                        Messages.send(p, t, TranslationKey.MOTD_PRESET_APPLIED, name);
                        show(plugin, p, service, origin);
                    }
            ));
        }

        DialogButton back = dev.zellys.nexus.dialog.DialogNavigation.backButton(plugin, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU, p -> show(plugin, p, service, origin));
        bridge.showMultiAction(player, title, body, actions, back, 2);
    }

    public static void showIcons(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull MotdService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        List<String> icons = service.listAvailableIcons();
        Component title = Component.text(t.get(TranslationKey.MOTD_BTN_ICON), NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(icons.isEmpty() ? TranslationKey.MOTD_ICONS_EMPTY : TranslationKey.MOTD_BTN_ICON_DESC), NexusDialogStyles.SOFT_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();
        for (String fileName : icons) {
            actions.add(new DialogButton(
                    "icon_" + fileName,
                    Component.text(fileName, NexusDialogStyles.PASTEL_MINT),
                    Component.text(t.get(TranslationKey.MOTD_BTN_ICON), NexusDialogStyles.DARK_GRAY),
                    p -> {
                        boolean updated = service.setIcon(fileName);
                        Messages.send(p, t, updated ? TranslationKey.MOTD_ICON_UPDATED : TranslationKey.MOTD_ICON_NOT_FOUND, fileName);
                        show(plugin, p, service, origin);
                    }
            ));
        }
        actions.add(new DialogButton(
                "manual_icon",
                Component.text(t.get(TranslationKey.MOTD_BTN_ICON_MANUAL), NexusDialogStyles.SOFT_BLUE),
                Component.text(t.get(TranslationKey.MOTD_PROMPT_ICON), NexusDialogStyles.DARK_GRAY),
                p -> showIconInput(plugin, p, service, origin)
        ));

        DialogButton back = dev.zellys.nexus.dialog.DialogNavigation.backButton(plugin, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU, p -> show(plugin, p, service, origin));
        bridge.showMultiAction(player, title, body, actions, back, 2);
    }

    public static void showIconInput(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull MotdService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            Messages.send(player, plugin.translator(), TranslationKey.CMD_USAGE, "/zn motd seticon <filename.png>");
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.MOTD_BTN_ICON), NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.MOTD_PROMPT_ICON), NexusDialogStyles.SOFT_GRAY))
        );

        DialogTextField field = DialogTextField.of("icon_file", Component.text(t.get(TranslationKey.MOTD_FIELD_ICON)), service.iconFile());

        bridge.showValueInput(player, title, body, field, input -> {
            if (input != null && !input.isBlank()) {
                String fileName = input.trim();
                boolean updated = service.setIcon(fileName);
                Messages.send(player, t, updated ? TranslationKey.MOTD_ICON_UPDATED : TranslationKey.MOTD_ICON_NOT_FOUND, fileName);
            }
            show(plugin, player, service, origin);
        }, dev.zellys.nexus.dialog.DialogNavigation.backButton(plugin, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU, p -> show(plugin, p, service, origin)));
    }

    public static void showLineInput(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull MotdService service, int lineIndex, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            Messages.send(player, plugin.translator(), TranslationKey.CMD_USAGE, "/zn motd setline " + lineIndex + " <text>");
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(lineIndex == 1 ? TranslationKey.MOTD_BTN_EDIT_LINE1 : TranslationKey.MOTD_BTN_EDIT_LINE2), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.MOTD_PROMPT_LINE), NexusDialogStyles.SOFT_GRAY))
        );

        String current = lineIndex == 1 ? service.line1() : service.line2();
        DialogTextField field = new DialogTextField("motd_line", Component.text(t.get(lineIndex == 1 ? TranslationKey.MOTD_INPUT_LINE1 : TranslationKey.MOTD_INPUT_LINE2)), current, dev.zellys.nexus.dialog.ConfigValueDialog.maxLength(plugin), 300,
                t.get(TranslationKey.DIALOG_SAVE), dev.zellys.nexus.dialog.ConfigValueDialog.lines(plugin));

        bridge.showValueInput(player, title, body, field, input -> {
            if (input != null) {
                input = input.replaceAll("\\R+", " ");
                if (lineIndex == 1) {
                    service.setLine1(input.trim());
                    Messages.send(player, t, TranslationKey.MOTD_LINE1_UPDATED);
                } else {
                    service.setLine2(input.trim());
                    Messages.send(player, t, TranslationKey.MOTD_LINE2_UPDATED);
                }
            }
            show(plugin, player, service, origin);
        }, dev.zellys.nexus.dialog.DialogNavigation.backButton(plugin, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU, p -> show(plugin, p, service, origin)));
    }

    private static String truncate(String text, int max) {
        if (text == null) return "";
        return text.length() > max ? text.substring(0, max) + "..." : text;
    }
}
