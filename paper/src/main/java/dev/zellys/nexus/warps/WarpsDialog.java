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
package dev.zellys.nexus.warps;

import dev.zellys.nexus.text.Messages;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogBodyEntry;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogChrome;
import dev.zellys.nexus.dialog.DialogNavigation;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.DialogTextField;
import dev.zellys.nexus.dialog.NexusDialogStyles;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class WarpsDialog {
    private WarpsDialog() {
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull WarpsService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.WARPS_DIALOG_TITLE), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);

        Map<String, WarpRecord> warps = service.getAllWarps();

        List<DialogBodyEntry> body = List.of(
                DialogChrome.breadcrumb(t, TranslationKey.MENU_TELEPORT, TranslationKey.WARPS_DIALOG_TITLE),
                DialogChrome.icon(Material.COMPASS, t.get(TranslationKey.WARPS_DIALOG_BODY)),
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.WARPS_COUNT, warps.size()), NexusDialogStyles.PASTEL_GOLD))
        );

        List<DialogButton> actions = new ArrayList<>();

        for (WarpRecord warp : warps.values()) {
            if (service.canAccessWarp(player, warp.name())) {
                String coords = String.format(Locale.ROOT, "%.0f, %.0f, %.0f", warp.x(), warp.y(), warp.z());
                actions.add(new DialogButton(
                        "warp_" + warp.name(),
                        Component.text(warp.name(), NexusDialogStyles.PASTEL_MINT),
                        Component.text(t.get(TranslationKey.DIALOG_COORDS_IN, coords, warp.world()), NexusDialogStyles.DARK_GRAY),
                        p -> {
                            bridge.closeDialog(p);
                            service.teleportToWarp(p, warp);
                        }
                ));
            }
        }

        if (player.hasPermission("zn.warps.admin")) {
            actions.add(new DialogButton(
                    "set_warp",
                    Component.text(t.get(TranslationKey.WARPS_BTN_SET), NexusDialogStyles.PASTEL_GOLD),
                    Component.text(t.get(TranslationKey.WARPS_BTN_CREATE_DESC), NexusDialogStyles.DARK_GRAY),
                    p -> showSetPrompt(plugin, p, service, origin)
            ));
            boolean holograms = dev.zellys.nexus.config.ModuleFlags.get(plugin, "warps", "holograms.enabled", false);
            actions.add(new DialogButton(
                    "holograms",
                    NexusDialogStyles.toggleButtonLabel(t.get(TranslationKey.WARPS_BTN_HOLOGRAMS), holograms),
                    Component.text(t.get(TranslationKey.WARPS_BTN_HOLOGRAMS_DESC), NexusDialogStyles.DARK_GRAY),
                    p -> {
                        p.performCommand("zn warps holograms " + (holograms ? "off" : "on"));
                        show(plugin, p, service, origin);
                    }
            ));
        }

        DialogButton exit = DialogNavigation.backButton(plugin, origin, p -> {
            if (origin == DialogOrigin.ROOT_MENU) {
                dev.zellys.nexus.dialog.UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });
        bridge.showMultiAction(player, title, body, DialogChrome.withSettings(plugin, player, "warps", actions, () -> show(plugin, player, service, origin)), exit, 2);
    }

    public static void showSetPrompt(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull WarpsService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            Messages.send(player, plugin.translator(), TranslationKey.CMD_USAGE, "/zn warps set <name>");
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.WARPS_BTN_SET), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.WARPS_PROMPT_SET), NexusDialogStyles.SOFT_GRAY))
        );

        DialogTextField field = DialogTextField.of("warp_name", Component.text(t.get(TranslationKey.WARPS_FIELD_NAME)), "spawn");

        bridge.showValueInput(player, title, body, field, input -> {
            if (input != null && !input.isBlank()) {
                String name = input.trim();
                service.addWarp(name, player.getLocation());
                Messages.send(player, t, TranslationKey.WARPS_SET_SUCCESS, name);
            }
            show(plugin, player, service, origin);
        }, dev.zellys.nexus.dialog.DialogNavigation.backButton(plugin, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU, p -> show(plugin, p, service, origin)));
    }
}
