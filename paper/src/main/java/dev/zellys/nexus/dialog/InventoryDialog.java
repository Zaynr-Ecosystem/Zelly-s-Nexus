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

import dev.zellys.nexus.text.Messages;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class InventoryDialog {
    private static final List<String> TARGET_ACTIONS = List.of("see", "endersee", "clear", "clone");
    private static final String FIELD_TARGET = "target";
    private static final String FIELD_ACTION = "action";

    private InventoryDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Component title = Component.text(
            plugin.translator().get(TranslationKey.DIALOG_INV_TITLE),
            NexusDialogStyles.SOFT_BLUE,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text(plugin.translator().get(TranslationKey.DIALOG_INV_BODY), NexusDialogStyles.SOFT_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();

        if (canUse(player, "clear")) {
            actions.add(new DialogButton(
                "clear",
                Component.text(plugin.translator().get(TranslationKey.DIALOG_INV_CLEAR_SELF), NexusDialogStyles.PASTEL_CORAL),
                Component.text(plugin.translator().get(TranslationKey.DIALOG_INV_CLEAR_DESC), NexusDialogStyles.DARK_GRAY),
                DialogActionGuard.onceClick("inventory:clear", p -> {
                    bridge.closeDialog(p);
                    p.performCommand("zn inventory clear");
                })
            ));
        }

        if (canUse(player, "rollback")) {
            actions.add(new DialogButton(
                "rollback",
                Component.text(plugin.translator().get(TranslationKey.DIALOG_INV_ROLLBACK_BTN), NexusDialogStyles.PASTEL_GOLD),
                Component.text(plugin.translator().get(TranslationKey.DIALOG_ROLLBACK_HINT), NexusDialogStyles.DARK_GRAY),
                DialogActionGuard.onceClick("inventory:rollback", p -> {
                    bridge.closeDialog(p);
                    p.performCommand("zn inventory snapshots");
                })
            ));
        }

        if (!targetActions(action -> canUse(player, action)).isEmpty()) {
            actions.add(new DialogButton(
                "player_actions",
                Component.text(plugin.translator().get(TranslationKey.DIALOG_INV_PLAYER_ACTIONS), NexusDialogStyles.SOFT_BLUE),
                Component.text(plugin.translator().get(TranslationKey.DIALOG_INV_PLAYER_ACTIONS_DESC), NexusDialogStyles.DARK_GRAY),
                p -> showTargetForm(plugin, bridge, p, backOrigin)
            ));
        }

        if (player.hasPermission("zn.inventory.admin") || player.hasPermission("zn.admin")) {
            actions.add(new DialogButton(
                "reload",
                Component.text(plugin.translator().get(TranslationKey.DIALOG_INV_RELOAD_BTN), NexusDialogStyles.SOFT_GRAY),
                Component.text(plugin.translator().get(TranslationKey.DIALOG_INV_RELOAD_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn inventory reload");
                    show(plugin, p, backOrigin);
                }
            ));
        }

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else if (backOrigin == DialogOrigin.ADMIN_MENU) {
                AdminMenuDialog.show(plugin, p, DialogOrigin.ROOT_MENU);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, dev.zellys.nexus.dialog.DialogChrome.framed(plugin.translator(), TranslationKey.DIALOG_INV_TITLE, org.bukkit.Material.CHEST, body), dev.zellys.nexus.dialog.DialogChrome.withSettings(plugin, player, "inventory", actions, () -> show(plugin, player, backOrigin)), exit, 2);
    }

    private static void showTargetForm(ZellysNexus plugin, DialogBridge bridge, Player player, DialogOrigin backOrigin) {
        Translator t = plugin.translator();
        List<String> targets = plugin.getServer().getOnlinePlayers().stream()
            .map(Player::getName)
            .filter(name -> !name.equalsIgnoreCase(player.getName()))
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();
        if (targets.isEmpty()) {
            Messages.send(player, t, TranslationKey.DIALOG_TP_REQUEST_NOBODY);
            return;
        }
        List<DialogFormField.Option> actionOptions = targetActions(action -> canUse(player, action)).stream()
            .map(action -> new DialogFormField.Option(action, Component.text(t.get(actionLabel(action)))))
            .toList();
        List<DialogFormField> fields = List.of(
            new DialogFormField.Dropdown(FIELD_TARGET, Component.text(t.get(TranslationKey.DIALOG_INV_TARGET_PLAYER)),
                targets.stream().map(name -> new DialogFormField.Option(name, Component.text(name))).toList(), targets.get(0)),
            new DialogFormField.Dropdown(FIELD_ACTION, Component.text(t.get(TranslationKey.DIALOG_INV_ACTION)),
                actionOptions, actionOptions.get(0).id())
        );
        DialogButton back = DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> show(plugin, p, backOrigin));
        bridge.showForm(player,
            Component.text(t.get(TranslationKey.DIALOG_INV_PLAYER_ACTIONS), NexusDialogStyles.SOFT_BLUE, TextDecoration.BOLD),
            List.of(),
            fields,
            Component.text(t.get(TranslationKey.DIALOG_INV_RUN), NexusDialogStyles.PASTEL_MINT),
            values -> {
                String action = values.choice(FIELD_ACTION);
                if (!needsConfirmation(action)) {
                    bridge.closeDialog(player);
                    player.performCommand(targetCommand(values));
                    return;
                }
                java.util.concurrent.atomic.AtomicBoolean fired = new java.util.concurrent.atomic.AtomicBoolean(false);
                bridge.showConfirmation(player,
                    Component.text(t.get(TranslationKey.DIALOG_INV_CLEAR_BTN), NexusDialogStyles.PASTEL_CORAL, TextDecoration.BOLD),
                    List.of(Component.text(t.get(TranslationKey.DIALOG_INV_CLEAR_CONFIRM, values.choice(FIELD_TARGET)), NexusDialogStyles.SOFT_GRAY)),
                    new DialogButton("confirm_clear", Component.text(t.get(TranslationKey.DIALOG_INV_CLEAR_BTN), NexusDialogStyles.PASTEL_CORAL),
                        Component.text(t.get(TranslationKey.DIALOG_INV_CLEAR_DESC), NexusDialogStyles.DARK_GRAY), p -> {
                        if (fired.compareAndSet(false, true)) {
                            bridge.closeDialog(p);
                            p.performCommand(targetCommand(values));
                        }
                    }),
                    back);
            },
            back);
    }

    static @NotNull List<String> targetActions(@NotNull java.util.function.Predicate<String> allowed) {
        return TARGET_ACTIONS.stream().filter(allowed).toList();
    }

    static @NotNull String targetCommand(@NotNull DialogFormValues values) {
        return "zn inventory " + values.choice(FIELD_ACTION) + " " + values.choice(FIELD_TARGET);
    }

    static boolean needsConfirmation(@NotNull String action) {
        return "clear".equals(action);
    }

    private static TranslationKey actionLabel(String action) {
        return switch (action) {
            case "see" -> TranslationKey.DIALOG_INV_SEE_BTN;
            case "endersee" -> TranslationKey.DIALOG_INV_ENDER_BTN;
            case "clear" -> TranslationKey.DIALOG_INV_CLEAR_BTN;
            default -> TranslationKey.DIALOG_INV_CLONE_BTN;
        };
    }

    static boolean canUse(Player player, String action) {
        return player.hasPermission("zn.inventory." + ("endersee".equals(action) ? "see" : action))
            || player.hasPermission("zn.admin")
            || player.hasPermission("zn.inventory.admin");
    }
}
