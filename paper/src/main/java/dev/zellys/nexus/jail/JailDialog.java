/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.jail;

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

public final class JailDialog {
    private JailDialog() {
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull JailService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.JAIL_DIALOG_TITLE), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);

        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.JAIL_DIALOG_BODY), NexusDialogStyles.SOFT_GRAY)),
                DialogBodyEntry.text(Component.text("Cells: " + service.getJailNames().size() + " | Inmates: " + service.getAllJailed().size(), NexusDialogStyles.PASTEL_GOLD))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
                "create",
                Component.text(t.get(TranslationKey.JAIL_BTN_CREATE), NexusDialogStyles.PASTEL_MINT),
                Component.text("Create new cell at your current location", NexusDialogStyles.DARK_GRAY),
                p -> showCreatePrompt(plugin, p, service, origin)
        ));

        actions.add(new DialogButton(
                "jailed",
                Component.text(t.get(TranslationKey.JAIL_BTN_JAILED), NexusDialogStyles.PASTEL_CORAL),
                Component.text("Open detained inmates management", NexusDialogStyles.DARK_GRAY),
                p -> {
                    bridge.closeDialog(p);
                    p.performCommand("zn jail jailed");
                }
        ));

        actions.add(new DialogButton(
                "unjail",
                Component.text(t.get(TranslationKey.JAIL_BTN_UNJAIL), NexusDialogStyles.PASTEL_GOLD),
                Component.text("Release player from detention early", NexusDialogStyles.DARK_GRAY),
                p -> showUnjailPrompt(plugin, p, service, origin)
        ));

        actions.add(new DialogButton(
                "list",
                Component.text(t.get(TranslationKey.JAIL_BTN_LIST), NexusDialogStyles.SOFT_BLUE),
                Component.text("Print configured jail cells in chat", NexusDialogStyles.DARK_GRAY),
                p -> {
                    List<String> cells = service.getJailNames();
                    p.sendMessage(t.get(TranslationKey.JAIL_LIST_HEADER, cells.size(), String.join(", ", cells)));
                    show(plugin, p, service, origin);
                }
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, origin, bridge::closeDialog);
        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }

    public static void showCreatePrompt(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull JailService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            player.sendMessage(plugin.translator().get(TranslationKey.CMD_USAGE, "/zn jail set <name>"));
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.JAIL_BTN_CREATE), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text("Enter unique name for this jail location:", NexusDialogStyles.SOFT_GRAY))
        );

        DialogTextField field = DialogTextField.of("jail_name", Component.text("Jail Name"), "");

        bridge.showValueInput(player, title, body, field, input -> {
            if (input != null && !input.isBlank()) {
                String name = input.trim();
                service.addJail(name, player.getLocation());
                player.sendMessage(t.get(TranslationKey.JAIL_SET, name));
            }
            show(plugin, player, service, origin);
        }, new DialogButton("back", Component.text(t.get(TranslationKey.DIALOG_BACK)), null, p -> show(plugin, p, service, origin)));
    }

    public static void showUnjailPrompt(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull JailService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            player.sendMessage(plugin.translator().get(TranslationKey.CMD_USAGE, "/zn jail unjail <player>"));
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.JAIL_BTN_UNJAIL), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text("Enter username of player to release:", NexusDialogStyles.SOFT_GRAY))
        );

        DialogTextField field = DialogTextField.of("player_name", Component.text("Player Name"), "");

        bridge.showValueInput(player, title, body, field, input -> {
            if (input != null && !input.isBlank()) {
                String name = input.trim();
                boolean unjailed = service.unjailPlayer(name);
                if (unjailed) {
                    player.sendMessage(t.get(TranslationKey.JAIL_PLAYER_UNJAILED, name));
                } else {
                    player.sendMessage(t.get(TranslationKey.JAIL_NOT_JAILED, name));
                }
            }
            show(plugin, player, service, origin);
        }, new DialogButton("back", Component.text(t.get(TranslationKey.DIALOG_BACK)), null, p -> show(plugin, p, service, origin)));
    }
}
