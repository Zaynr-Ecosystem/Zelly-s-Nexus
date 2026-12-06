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
package dev.zellys.nexus.jail;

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
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.JAIL_DIALOG_STATUS, service.getJailNames().size(), service.getAllJailed().size()), NexusDialogStyles.PASTEL_GOLD))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
                "create",
                Component.text(t.get(TranslationKey.JAIL_BTN_CREATE), NexusDialogStyles.PASTEL_MINT),
                Component.text(t.get(TranslationKey.JAIL_BTN_CREATE_DESC), NexusDialogStyles.DARK_GRAY),
                p -> showCreatePrompt(plugin, p, service, origin)
        ));

        actions.add(new DialogButton(
                "jailed",
                Component.text(t.get(TranslationKey.JAIL_BTN_JAILED), NexusDialogStyles.PASTEL_CORAL),
                Component.text(t.get(TranslationKey.JAIL_BTN_JAILED_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    bridge.closeDialog(p);
                    p.performCommand("zn jail jailed");
                }
        ));

        actions.add(new DialogButton(
                "unjail",
                Component.text(t.get(TranslationKey.JAIL_BTN_UNJAIL), NexusDialogStyles.PASTEL_GOLD),
                Component.text(t.get(TranslationKey.JAIL_BTN_UNJAIL_DESC), NexusDialogStyles.DARK_GRAY),
                p -> showUnjailPrompt(plugin, p, service, origin)
        ));

        actions.add(new DialogButton(
                "jail_player",
                Component.text(t.get(TranslationKey.JAIL_BTN_JAIL_PLAYER), NexusDialogStyles.PASTEL_GOLD),
                Component.text(t.get(TranslationKey.JAIL_BTN_JAIL_PLAYER_DESC), NexusDialogStyles.DARK_GRAY),
                p -> showJailPlayerPrompt(plugin, p, service, origin)
        ));

        actions.add(new DialogButton(
                "del_cell",
                Component.text(t.get(TranslationKey.JAIL_BTN_DELETE), NexusDialogStyles.PASTEL_CORAL),
                Component.text(t.get(TranslationKey.JAIL_BTN_DELETE_DESC), NexusDialogStyles.DARK_GRAY),
                p -> showDeleteCellPrompt(plugin, p, service, origin)
        ));

        actions.add(new DialogButton(
                "list",
                Component.text(t.get(TranslationKey.JAIL_BTN_LIST), NexusDialogStyles.SOFT_BLUE),
                Component.text(t.get(TranslationKey.JAIL_BTN_LIST_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    List<String> cells = service.getJailNames();
                    Messages.send(p, t, TranslationKey.JAIL_LIST_HEADER, cells.size(), String.join(", ", cells));
                    show(plugin, p, service, origin);
                }
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, origin, bridge::closeDialog);
        bridge.showMultiAction(player, title, dev.zellys.nexus.dialog.DialogChrome.framed(plugin.translator(), TranslationKey.JAIL_DIALOG_TITLE, org.bukkit.Material.IRON_BARS, body), dev.zellys.nexus.dialog.DialogChrome.withSettings(plugin, player, "jail", actions, () -> show(plugin, player, service, origin)), exit, 2);
    }

    public static void showJailPlayerPrompt(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull JailService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            Messages.send(player, plugin.translator(), TranslationKey.CMD_USAGE, "/zn jail player <player> <jail> [duration] [reason]");
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.JAIL_BTN_JAIL_PLAYER), NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.JAIL_PROMPT_JAIL_PLAYER), NexusDialogStyles.SOFT_GRAY))
        );

        DialogTextField field = new DialogTextField("jail_args", Component.text(t.get(TranslationKey.JAIL_FIELD_PLAYER_ARGS)), "", 128, DialogTextField.DEFAULT_WIDTH, DialogTextField.DEFAULT_CONFIRM);

        java.util.concurrent.atomic.AtomicBoolean jailFired = new java.util.concurrent.atomic.AtomicBoolean(false);
        bridge.showValueInput(player, title, body, field, input -> {
            if (input != null && !input.isBlank()) {
                if (!jailFired.compareAndSet(false, true)) {
                    return;
                }
                dev.zellys.nexus.dialog.DialogActionGuard.runExclusive(player.getUniqueId(), "jail:jail", () -> {
                    player.performCommand("zn jail player " + input.trim());
                    show(plugin, player, service, origin);
                });
                return;
            }
            show(plugin, player, service, origin);
        }, dev.zellys.nexus.dialog.DialogNavigation.backButton(plugin, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU, p -> show(plugin, p, service, origin)));
    }

    public static void showDeleteCellPrompt(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull JailService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            Messages.send(player, plugin.translator(), TranslationKey.CMD_USAGE, "/zn jail del <name>");
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.JAIL_BTN_DELETE), NexusDialogStyles.PASTEL_CORAL, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.JAIL_PROMPT_DELETE), NexusDialogStyles.SOFT_GRAY))
        );

        DialogTextField field = DialogTextField.of("jail_name", Component.text(t.get(TranslationKey.JAIL_FIELD_NAME)), "");

        java.util.concurrent.atomic.AtomicBoolean deleteFired = new java.util.concurrent.atomic.AtomicBoolean(false);
        bridge.showValueInput(player, title, body, field, input -> {
            if (input != null && !input.isBlank()) {
                if (!deleteFired.compareAndSet(false, true)) {
                    return;
                }
                String name = input.trim();
                dev.zellys.nexus.dialog.DialogActionGuard.runExclusive(player.getUniqueId(), "jail:delete:" + name, () -> {
                    boolean deleted = service.deleteJail(name);
                    Messages.send(player, t, deleted ? TranslationKey.JAIL_DELETED : TranslationKey.JAIL_NOT_FOUND, name);
                    show(plugin, player, service, origin);
                });
                return;
            }
            show(plugin, player, service, origin);
        }, dev.zellys.nexus.dialog.DialogNavigation.backButton(plugin, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU, p -> show(plugin, p, service, origin)));
    }

    public static void showCreatePrompt(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull JailService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            Messages.send(player, plugin.translator(), TranslationKey.CMD_USAGE, "/zn jail set <name>");
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.JAIL_BTN_CREATE), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.JAIL_PROMPT_NAME), NexusDialogStyles.SOFT_GRAY))
        );

        DialogTextField field = DialogTextField.of("jail_name", Component.text(t.get(TranslationKey.JAIL_FIELD_NAME)), "");

        bridge.showValueInput(player, title, body, field, input -> {
            if (input != null && !input.isBlank()) {
                String name = input.trim();
                service.addJail(name, player.getLocation());
                Messages.send(player, t, TranslationKey.JAIL_SET, name);
            }
            show(plugin, player, service, origin);
        }, dev.zellys.nexus.dialog.DialogNavigation.backButton(plugin, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU, p -> show(plugin, p, service, origin)));
    }

    public static void showUnjailPrompt(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull JailService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            Messages.send(player, plugin.translator(), TranslationKey.CMD_USAGE, "/zn jail unjail <player>");
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.JAIL_BTN_UNJAIL), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.JAIL_PROMPT_UNJAIL), NexusDialogStyles.SOFT_GRAY))
        );

        DialogTextField field = DialogTextField.of("player_name", Component.text(t.get(TranslationKey.WHITELIST_INPUT_PLAYER)), "");

        java.util.concurrent.atomic.AtomicBoolean unjailFired = new java.util.concurrent.atomic.AtomicBoolean(false);
        bridge.showValueInput(player, title, body, field, input -> {
            if (input != null && !input.isBlank()) {
                if (!unjailFired.compareAndSet(false, true)) {
                    return;
                }
                String name = input.trim();
                dev.zellys.nexus.dialog.DialogActionGuard.runExclusive(player.getUniqueId(), "jail:unjail:" + name, () -> {
                    boolean unjailed = service.unjailPlayer(name);
                    if (unjailed) {
                        Messages.send(player, t, TranslationKey.JAIL_PLAYER_UNJAILED, name);
                    } else {
                        Messages.send(player, t, TranslationKey.JAIL_NOT_JAILED, name);
                    }
                    show(plugin, player, service, origin);
                });
                return;
            }
            show(plugin, player, service, origin);
        }, dev.zellys.nexus.dialog.DialogNavigation.backButton(plugin, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU, p -> show(plugin, p, service, origin)));
    }
}
