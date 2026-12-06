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
import dev.zellys.nexus.menu.MenuModules;
import dev.zellys.nexus.common.translation.Translator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class TeleportDialog {
    private static final String REQUEST_TARGET = "target";
    private static final String REQUEST_HERE = "here";

    private TeleportDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Component title = Component.text(
            plugin.translator().get(TranslationKey.MENU_TELEPORT),
            NexusDialogStyles.SOFT_BLUE,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogChrome.breadcrumb(plugin.translator(), TranslationKey.MENU_TELEPORT),
            DialogChrome.icon(Material.ENDER_PEARL, plugin.translator().get(TranslationKey.MENU_TELEPORT_TIP))
        );

        List<DialogButton> actions = new ArrayList<>();

        if (canUse(player, "spawn")) {
            actions.add(new DialogButton(
                "spawn",
                Component.text(plugin.translator().get(TranslationKey.DIALOG_TOOLKIT_SPAWN), NexusDialogStyles.PASTEL_MINT),
                Component.text(plugin.translator().get(TranslationKey.DIALOG_TP_SPAWN_DESC), NexusDialogStyles.DARK_GRAY),
                p -> run(bridge, p, "zn toolkit spawn")
            ));
        }

        if (canUse(player, "home")) {
            String home = MenuModules.enabled(plugin, "homes") ? "zn homes tp home" : "zn toolkit home";
            actions.add(new DialogButton(
                "home",
                Component.text(plugin.translator().get(TranslationKey.DIALOG_TOOLKIT_HOMES_TITLE), NexusDialogStyles.PASTEL_GOLD),
                Component.text(plugin.translator().get(TranslationKey.DIALOG_TP_HOME_DESC), NexusDialogStyles.DARK_GRAY),
                p -> run(bridge, p, home)
            ));

            String homes = MenuModules.enabled(plugin, "homes") ? "zn homes list" : "zn toolkit homes";
            actions.add(new DialogButton(
                "homes",
                Component.text(plugin.translator().get(TranslationKey.HOMES_BTN_LIST), NexusDialogStyles.SOFT_BLUE),
                Component.text(plugin.translator().get(TranslationKey.HOMES_DIALOG_BODY), NexusDialogStyles.DARK_GRAY),
                p -> run(bridge, p, homes)
            ));
        }

        if (MenuModules.enabled(plugin, "warps") && player.hasPermission("zn.warps.use")) {
            String warps = "zn warps list";
            actions.add(new DialogButton(
                "warps",
                Component.text(plugin.translator().get(TranslationKey.WARPS_DIALOG_TITLE), NexusDialogStyles.PASTEL_PURPLE),
                Component.text(plugin.translator().get(TranslationKey.WARPS_DIALOG_BODY), NexusDialogStyles.DARK_GRAY),
                p -> run(bridge, p, warps)
            ));
        }

        if (canUse(player, "rtp")) {
            actions.add(new DialogButton(
                "rtp",
                Component.text(plugin.translator().get(TranslationKey.DIALOG_TOOLKIT_TPR), NexusDialogStyles.PASTEL_CORAL),
                Component.text(plugin.translator().get(TranslationKey.DIALOG_TP_TPR_DESC), NexusDialogStyles.DARK_GRAY),
                p -> run(bridge, p, "zn toolkit rtp")
            ));
        }

        if (canUse(player, "back")) {
            actions.add(new DialogButton(
                "back",
                Component.text(plugin.translator().get(TranslationKey.DIALOG_TOOLKIT_BACK), NexusDialogStyles.SOFT_GRAY),
                Component.text(plugin.translator().get(TranslationKey.DIALOG_TP_BACK_DESC), NexusDialogStyles.DARK_GRAY),
                p -> run(bridge, p, "zn toolkit back")
            ));
        }

        if (canUse(player, "tpa")) {
            actions.add(new DialogButton(
                "request",
                Component.text(plugin.translator().get(TranslationKey.DIALOG_TP_REQUEST), NexusDialogStyles.PASTEL_GOLD),
                Component.text(plugin.translator().get(TranslationKey.DIALOG_TP_REQUEST_DESC), NexusDialogStyles.DARK_GRAY),
                p -> showRequestForm(plugin, p, bridge, backOrigin)
            ));
        }

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }

    static void showRequestForm(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogBridge bridge, @NotNull DialogOrigin backOrigin) {
        Translator t = plugin.translator();
        List<String> candidates = requestCandidates(
            plugin.getServer().getOnlinePlayers().stream().map(Player::getName).toList(),
            player.getName());
        if (candidates.isEmpty()) {
            Messages.send(player, t, TranslationKey.DIALOG_TP_REQUEST_NOBODY);
            return;
        }
        Component title = Component.text(t.get(TranslationKey.DIALOG_TP_REQUEST), NexusDialogStyles.SOFT_BLUE, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_TP_REQUEST_DESC), NexusDialogStyles.SOFT_GRAY))
        );
        DialogButton back = DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> show(plugin, p, backOrigin));
        bridge.showForm(player, title, body, requestFields(t, candidates),
            Component.text(t.get(TranslationKey.DIALOG_TP_REQUEST_SEND), NexusDialogStyles.PASTEL_MINT),
            values -> run(bridge, player, requestCommand(values)),
            back);
    }

    static @NotNull List<String> requestCandidates(@NotNull Collection<String> online, @NotNull String self) {
        return online.stream()
            .filter(name -> !name.equalsIgnoreCase(self))
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();
    }

    static @NotNull List<DialogFormField> requestFields(@NotNull Translator t, @NotNull List<String> candidates) {
        List<DialogFormField.Option> options = candidates.stream()
            .map(name -> new DialogFormField.Option(name, Component.text(name)))
            .toList();
        return List.of(
            new DialogFormField.Dropdown(REQUEST_TARGET, Component.text(t.get(TranslationKey.DIALOG_TP_REQUEST_TARGET)), options, candidates.get(0)),
            new DialogFormField.Toggle(REQUEST_HERE, Component.text(t.get(TranslationKey.DIALOG_TP_REQUEST_HERE)), false)
        );
    }

    static @NotNull String requestCommand(@NotNull DialogFormValues values) {
        String verb = values.toggle(REQUEST_HERE) ? "tpahere" : "tpa";
        return "zn toolkit " + verb + " " + values.choice(REQUEST_TARGET);
    }

    private static boolean canUse(Player player, String action) {
        return player.hasPermission("zn.teleport." + action)
            || player.hasPermission("zn.toolkit." + action)
            || player.hasPermission("zn.admin")
            || player.hasPermission("zn.toolkit.admin");
    }

    private static void run(DialogBridge bridge, Player player, String command) {
        bridge.closeDialog(player);
        player.performCommand(command);
    }
}
