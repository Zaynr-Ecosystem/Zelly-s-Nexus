/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.whitelist;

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

public final class WhitelistDialog {
    private WhitelistDialog() {
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull WhitelistService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.WHITELIST_DIALOG_TITLE), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        boolean active = service.isWhitelistEnabled();

        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.WHITELIST_DIALOG_BODY), NexusDialogStyles.SOFT_GRAY)),
                DialogBodyEntry.text(Component.text("Status: " + (active ? "[v] Active" : "[x] Inactive") + " (" + service.getWhitelistedPlayerNames().size() + " players)", active ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.PASTEL_CORAL))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
                "toggle",
                Component.text(t.get(TranslationKey.WHITELIST_BTN_TOGGLE) + ": " + (active ? "Disable" : "Enable"), active ? NexusDialogStyles.PASTEL_CORAL : NexusDialogStyles.PASTEL_MINT),
                Component.text("Turn server whitelist on or off", NexusDialogStyles.DARK_GRAY),
                p -> {
                    boolean newState = !service.isWhitelistEnabled();
                    service.setWhitelistEnabled(newState);
                    p.sendMessage(t.get(newState ? TranslationKey.WHITELIST_ENABLED : TranslationKey.WHITELIST_DISABLED));
                    show(plugin, p, service, origin);
                }
        ));

        actions.add(new DialogButton(
                "add",
                Component.text(t.get(TranslationKey.WHITELIST_BTN_ADD), NexusDialogStyles.PASTEL_GOLD),
                Component.text("Add player by username to whitelist", NexusDialogStyles.DARK_GRAY),
                p -> showAddPrompt(plugin, p, service, origin)
        ));

        actions.add(new DialogButton(
                "list",
                Component.text(t.get(TranslationKey.WHITELIST_BTN_LIST), NexusDialogStyles.SOFT_BLUE),
                Component.text("List whitelisted players in chat", NexusDialogStyles.DARK_GRAY),
                p -> {
                    bridge.closeDialog(p);
                    p.performCommand("zn whitelist list");
                }
        ));

        actions.add(new DialogButton(
                "reload",
                Component.text("Reload Whitelist", NexusDialogStyles.PASTEL_PURPLE),
                Component.text("Reload whitelist file from disk", NexusDialogStyles.DARK_GRAY),
                p -> {
                    service.reload();
                    p.sendMessage(t.get(TranslationKey.WHITELIST_RELOADED));
                    show(plugin, p, service, origin);
                }
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, origin, bridge::closeDialog);
        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }

    public static void showAddPrompt(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull WhitelistService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            player.sendMessage(plugin.translator().get(TranslationKey.CMD_USAGE, "/zn whitelist add <player>"));
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.WHITELIST_BTN_ADD), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text("Enter username (supports Bedrock prefix like .name):", NexusDialogStyles.SOFT_GRAY))
        );

        DialogTextField field = DialogTextField.of("player_name", Component.text(t.get(TranslationKey.WHITELIST_INPUT_PLAYER)), "");

        bridge.showValueInput(player, title, body, field, input -> {
            if (input != null && !input.isBlank()) {
                String name = input.trim();
                boolean added = service.addPlayer(name);
                player.sendMessage(t.get(added ? TranslationKey.WHITELIST_ADDED : TranslationKey.WHITELIST_ALREADY_ADDED, name));
            }
            show(plugin, player, service, origin);
        }, new DialogButton("back", Component.text(t.get(TranslationKey.DIALOG_BACK)), null, p -> show(plugin, p, service, origin)));
    }
}
