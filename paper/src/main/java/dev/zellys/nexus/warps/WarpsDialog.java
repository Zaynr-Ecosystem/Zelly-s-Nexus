/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.warps;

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
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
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
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.WARPS_DIALOG_BODY), NexusDialogStyles.SOFT_GRAY)),
                DialogBodyEntry.text(Component.text("Available Warps: " + warps.size(), NexusDialogStyles.PASTEL_GOLD))
        );

        List<DialogButton> actions = new ArrayList<>();

        for (WarpRecord warp : warps.values()) {
            if (service.canAccessWarp(player, warp.name())) {
                actions.add(new DialogButton(
                        "warp_" + warp.name(),
                        Component.text(warp.name(), NexusDialogStyles.PASTEL_MINT),
                        Component.text(String.format("%.0f, %.0f, %.0f in %s", warp.x(), warp.y(), warp.z(), warp.world()), NexusDialogStyles.DARK_GRAY),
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
                    Component.text("Create new warp at current position", NexusDialogStyles.DARK_GRAY),
                    p -> showSetPrompt(plugin, p, service, origin)
            ));
        }

        DialogButton exit = DialogNavigation.backButton(plugin, origin, bridge::closeDialog);
        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }

    public static void showSetPrompt(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull WarpsService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            player.sendMessage(plugin.translator().get(TranslationKey.CMD_USAGE, "/setwarp <name>"));
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.WARPS_BTN_SET), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text("Enter unique name for this warp destination:", NexusDialogStyles.SOFT_GRAY))
        );

        DialogTextField field = DialogTextField.of("warp_name", Component.text("Warp Name"), "spawn");

        bridge.showValueInput(player, title, body, field, input -> {
            if (input != null && !input.isBlank()) {
                String name = input.trim();
                service.addWarp(name, player.getLocation());
                player.sendMessage(t.get(TranslationKey.WARPS_SET_SUCCESS, name));
            }
            show(plugin, player, service, origin);
        }, new DialogButton("back", Component.text(t.get(TranslationKey.DIALOG_BACK)), null, p -> show(plugin, p, service, origin)));
    }
}
