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
package dev.zellys.nexus.homes;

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

public final class HomesDialog {
    private HomesDialog() {
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull HomesService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.HOMES_DIALOG_TITLE), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);

        Map<String, HomeRecord> homes = service.getHomes(player.getUniqueId());
        int max = service.getMaxHomes(player);

        List<DialogBodyEntry> body = List.of(
                DialogChrome.breadcrumb(t, TranslationKey.MENU_TELEPORT, TranslationKey.HOMES_DIALOG_TITLE),
                DialogChrome.icon(Material.RED_BED, t.get(TranslationKey.HOMES_DIALOG_BODY)),
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.HOMES_COUNT, homes.size(), max), NexusDialogStyles.PASTEL_GOLD))
        );

        List<DialogButton> actions = new ArrayList<>();

        for (HomeRecord home : homes.values()) {
            String coords = String.format(Locale.ROOT, "%.0f, %.0f, %.0f", home.x(), home.y(), home.z());
            actions.add(new DialogButton(
                    "home_" + home.name(),
                    Component.text(home.name(), NexusDialogStyles.PASTEL_MINT),
                    Component.text(t.get(TranslationKey.DIALOG_COORDS_IN, coords, home.world()), NexusDialogStyles.DARK_GRAY),
                    p -> showHomeActions(plugin, p, service, home, origin)
            ));
        }

        actions.add(new DialogButton(
                "set_home",
                Component.text(t.get(TranslationKey.HOMES_BTN_SET), NexusDialogStyles.PASTEL_GOLD),
                Component.text(t.get(TranslationKey.HOMES_BTN_CREATE_DESC), NexusDialogStyles.DARK_GRAY),
                p -> showSetPrompt(plugin, p, service, origin)
        ));

        actions.add(new DialogButton(
                "visit",
                Component.text(t.get(TranslationKey.HOMES_BTN_VISIT), NexusDialogStyles.PASTEL_BLUE),
                Component.text(t.get(TranslationKey.HOMES_BTN_VISIT_DESC), NexusDialogStyles.DARK_GRAY),
                p -> showPublic(plugin, p, service, origin)
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, origin, p -> {
            if (origin == DialogOrigin.ROOT_MENU) {
                dev.zellys.nexus.dialog.UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });
        bridge.showMultiAction(player, title, body, DialogChrome.withSettings(plugin, player, "homes", actions, () -> show(plugin, player, service, origin)), exit, 2);
    }

    /** The public homes of other players; each button runs /zn homes tp <player> <home>. */
    public static void showPublic(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull HomesService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        List<DialogButton> actions = new ArrayList<>();
        for (Map.Entry<java.util.UUID, HomeRecord> entry : service.publicHomes(player.getUniqueId())) {
            String owner = plugin.getServer().getOfflinePlayer(entry.getKey()).getName();
            if (owner == null) {
                continue;
            }
            String name = entry.getValue().name();
            actions.add(new DialogButton("visit_" + owner + "_" + name,
                    Component.text(owner + ": " + name, NexusDialogStyles.PASTEL_MINT),
                    Component.text(t.get(TranslationKey.HOMES_BTN_VISIT_DESC), NexusDialogStyles.DARK_GRAY),
                    p -> {
                        bridge.closeDialog(p);
                        p.performCommand("zn homes tp " + owner + " " + name);
                    }));
        }
        List<DialogBodyEntry> body = List.of(DialogChrome.icon(Material.COMPASS,
                t.get(actions.isEmpty() ? TranslationKey.HOMES_VISIT_NONE : TranslationKey.HOMES_BTN_VISIT_DESC)));
        bridge.showMultiAction(player, Component.text(t.get(TranslationKey.HOMES_BTN_VISIT), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD),
                body, actions, DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> show(plugin, p, service, origin)), 2);
    }

    public static void showHomeActions(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull HomesService service, @NotNull HomeRecord home, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) return;
        Translator t = plugin.translator();
        Component title = Component.text(home.name(), NexusDialogStyles.PASTEL_MINT, TextDecoration.BOLD);
        String homeCoords = String.format(Locale.ROOT, "%.0f, %.0f, %.0f", home.x(), home.y(), home.z());
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_COORDS_IN, homeCoords, home.world()), NexusDialogStyles.SOFT_GRAY))
        );
        List<DialogButton> buttons = List.of(
                new DialogButton("tp", Component.text(t.get(TranslationKey.HOMES_BTN_TP), NexusDialogStyles.PASTEL_MINT), Component.text(t.get(TranslationKey.HOMES_BTN_TP_DESC), NexusDialogStyles.DARK_GRAY), p -> {
                    bridge.closeDialog(p);
                    service.teleportToHome(p, home);
                }),
                new DialogButton("rename", Component.text(t.get(TranslationKey.HOMES_BTN_RENAME), NexusDialogStyles.PASTEL_BLUE), Component.text(t.get(TranslationKey.HOMES_BTN_RENAME_DESC), NexusDialogStyles.DARK_GRAY), p -> {
                    showRenamePrompt(plugin, p, service, home, origin);
                }),
                new DialogButton("relocate", Component.text(t.get(TranslationKey.HOMES_BTN_RELOCATE), NexusDialogStyles.PASTEL_GOLD), Component.text(t.get(TranslationKey.HOMES_BTN_RELOCATE_DESC), NexusDialogStyles.DARK_GRAY), p -> {
                    if (service.setHome(p, home.name())) {
                        Messages.send(p, t, TranslationKey.HOMES_SET_SUCCESS, home.name());
                    }
                    HomeRecord updated = service.getHome(p.getUniqueId(), home.name());
                    showHomeActions(plugin, p, service, updated != null ? updated : home, origin);
                }),
                new DialogButton("public", Component.text(t.get(home.isPublic() ? TranslationKey.HOMES_BTN_MAKE_PRIVATE : TranslationKey.HOMES_BTN_MAKE_PUBLIC), NexusDialogStyles.PASTEL_PURPLE), Component.text(t.get(TranslationKey.HOMES_BTN_PUBLIC_DESC), NexusDialogStyles.DARK_GRAY), p -> {
                    p.performCommand("zn homes public " + home.name() + " " + !home.isPublic());
                    HomeRecord updated = service.getHome(p.getUniqueId(), home.name());
                    showHomeActions(plugin, p, service, updated != null ? updated : home, origin);
                }),
                new DialogButton("del", Component.text(t.get(TranslationKey.HOMES_BTN_DEL), NexusDialogStyles.PASTEL_CORAL), Component.text(t.get(TranslationKey.HOMES_BTN_DEL_DESC), NexusDialogStyles.DARK_GRAY), p -> {
                    showDeleteConfirm(plugin, p, service, home, origin);
                })
        );
        bridge.showMultiAction(player, title, body, buttons, dev.zellys.nexus.dialog.DialogNavigation.backButton(plugin, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU, p -> show(plugin, p, service, origin)), 1);
    }

    public static void showDeleteConfirm(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull HomesService service, @NotNull HomeRecord home, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) return;
        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.HOMES_BTN_DEL), NexusDialogStyles.PASTEL_CORAL, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.HOMES_CONFIRM_DEL_BODY, home.name()), NexusDialogStyles.SOFT_GRAY))
        );
        List<DialogButton> buttons = List.of(
                new DialogButton("confirm_del", Component.text(t.get(TranslationKey.HOMES_BTN_CONFIRM_DEL), NexusDialogStyles.PASTEL_CORAL), Component.text(t.get(TranslationKey.HOMES_BTN_CONFIRM_DEL_DESC), NexusDialogStyles.DARK_GRAY),
                        dev.zellys.nexus.dialog.DialogActionGuard.onceClick("homes:delete:" + home.name(), p -> {
                            service.deleteHome(p.getUniqueId(), home.name());
                            Messages.send(p, t, TranslationKey.HOMES_DEL_SUCCESS, home.name());
                            show(plugin, p, service, origin);
                        }))
        );
        bridge.showMultiAction(player, title, body, buttons, dev.zellys.nexus.dialog.DialogNavigation.backButton(plugin, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU, p -> showHomeActions(plugin, p, service, home, origin)), 1);
    }

    public static void showSetPrompt(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull HomesService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            Messages.send(player, plugin.translator(), TranslationKey.CMD_USAGE, "/zn homes set <name>");
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.HOMES_BTN_SET), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.HOMES_PROMPT_SET), NexusDialogStyles.SOFT_GRAY))
        );

        DialogTextField field = DialogTextField.of("home_name", Component.text(t.get(TranslationKey.HOMES_FIELD_NAME)), "home");

        bridge.showValueInput(player, title, body, field, input -> {
            if (input != null && !input.isBlank()) {
                String name = input.trim();
                if (!HomesService.isValidHomeName(name)) {
                    Messages.send(player, t, TranslationKey.HOMES_INVALID_NAME);
                } else {
                    boolean set = service.setHome(player, name);
                    if (set) {
                        Messages.send(player, t, TranslationKey.HOMES_SET_SUCCESS, name);
                    } else {
                        int max = service.getMaxHomes(player);
                        Messages.send(player, t, TranslationKey.HOMES_LIMIT_REACHED, service.getHomes(player.getUniqueId()).size(), max);
                    }
                }
            }
            show(plugin, player, service, origin);
        }, dev.zellys.nexus.dialog.DialogNavigation.backButton(plugin, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU, p -> show(plugin, p, service, origin)));
    }

    public static void showRenamePrompt(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull HomesService service, @NotNull HomeRecord home, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) return;

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.HOMES_BTN_RENAME), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.HOMES_PROMPT_RENAME, home.name()), NexusDialogStyles.SOFT_GRAY))
        );

        DialogTextField field = DialogTextField.of("new_name", Component.text(t.get(TranslationKey.HOMES_FIELD_NAME)), home.name());

        bridge.showValueInput(player, title, body, field, input -> {
            if (input != null && !input.isBlank()) {
                String newName = input.trim();
                if (!HomesService.isValidHomeName(newName)) {
                    Messages.send(player, t, TranslationKey.HOMES_INVALID_NAME);
                } else {
                    boolean ok = service.renameHome(player.getUniqueId(), home.name(), newName);
                    if (ok) {
                        Messages.send(player, t, TranslationKey.HOMES_RENAME_SUCCESS, home.name(), newName);
                    } else {
                        Messages.send(player, t, TranslationKey.HOMES_ALREADY_EXISTS, newName);
                    }
                }
            }
            show(plugin, player, service, origin);
        }, dev.zellys.nexus.dialog.DialogNavigation.backButton(plugin, dev.zellys.nexus.dialog.DialogOrigin.ROOT_MENU, p -> showHomeActions(plugin, p, service, home, origin)));
    }
}
