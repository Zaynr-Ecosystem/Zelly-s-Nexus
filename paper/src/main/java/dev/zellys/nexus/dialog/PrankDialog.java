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

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.permission.PermissionTiers;
import dev.zellys.nexus.text.Messages;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class PrankDialog {

    private PrankDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player) {
        show(plugin, player, DialogOrigin.NONE);
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        showForTarget(plugin, player, null, backOrigin);
    }

    public static void showForTarget(@NotNull ZellysNexus plugin, @NotNull Player player, @Nullable Player target, @NotNull DialogOrigin backOrigin) {
        if (!plugin.isClientModActive()) {
            Messages.send(player, plugin.translator(), TranslationKey.CLIENTMOD_FEATURE_DISABLED);
            return;
        }
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Component title = Component.text(
            target != null ? plugin.translator().get(TranslationKey.MENU_PRANK) + ": " + target.getName() : plugin.translator().get(TranslationKey.MENU_PRANK),
            NexusDialogStyles.PASTEL_CORAL,
            TextDecoration.BOLD
        );

        Player subject = target != null ? target : player;
        String world = subject.getWorld() != null ? subject.getWorld().getName() : "";
        boolean allowed = plugin.config() == null || plugin.config().toolkit().prankAllowedIn(world);
        boolean admin = PermissionTiers.admin(player);
        if (!allowed && !admin) {
            Messages.send(player, plugin.translator(), TranslationKey.TOOLKIT_PRANK_WORLD_DISABLED, world, world);
            return;
        }

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(allowed
                ? Component.text(plugin.translator().get(TranslationKey.MENU_PRANK_TIP), NexusDialogStyles.SOFT_GRAY)
                : Component.text(plugin.translator().get(TranslationKey.TOOLKIT_PRANK_WORLD_DISABLED, world, world), NexusDialogStyles.PASTEL_CORAL))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
            "level_1",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_PRANK_LEVEL_BTN, "1"), NexusDialogStyles.SOFT_BLUE),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_PRANK_LEVEL_DESC, "1"), NexusDialogStyles.DARK_GRAY),
            p -> triggerPrank(plugin, p, target, "1", backOrigin)
        ));

        actions.add(new DialogButton(
            "level_2",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_PRANK_LEVEL_BTN, "2"), NexusDialogStyles.PASTEL_MINT),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_PRANK_LEVEL_DESC, "2"), NexusDialogStyles.DARK_GRAY),
            p -> triggerPrank(plugin, p, target, "2", backOrigin)
        ));

        actions.add(new DialogButton(
            "level_3",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_PRANK_LEVEL_BTN, "3"), NexusDialogStyles.PASTEL_GOLD),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_PRANK_LEVEL_DESC, "3"), NexusDialogStyles.DARK_GRAY),
            p -> triggerPrank(plugin, p, target, "3", backOrigin)
        ));

        actions.add(new DialogButton(
            "level_4",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_PRANK_LEVEL_BTN, "4"), NexusDialogStyles.PASTEL_PURPLE),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_PRANK_LEVEL_DESC, "4"), NexusDialogStyles.DARK_GRAY),
            p -> triggerPrank(plugin, p, target, "4", backOrigin)
        ));

        actions.add(new DialogButton(
            "level_5",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_PRANK_LEVEL_BTN, "5"), NexusDialogStyles.PASTEL_CORAL),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_PRANK_LEVEL_DESC, "5"), NexusDialogStyles.DARK_GRAY),
            p -> triggerPrank(plugin, p, target, "5", backOrigin)
        ));

        actions.add(new DialogButton(
            "level_5_5",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_PRANK_LEVEL_BTN, "5.5"), NexusDialogStyles.PASTEL_CORAL),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_PRANK_LEVEL_DESC, "5.5"), NexusDialogStyles.DARK_GRAY),
            p -> triggerPrank(plugin, p, target, "5.5", backOrigin)
        ));

        actions.add(new DialogButton(
            "level_6",
            Component.text(plugin.translator().get(TranslationKey.DIALOG_PRANK_LEVEL_BTN, "6"), NexusDialogStyles.PASTEL_CORAL),
            Component.text(plugin.translator().get(TranslationKey.DIALOG_PRANK_LEVEL_DESC, "6"), NexusDialogStyles.DARK_GRAY),
            p -> triggerPrank(plugin, p, target, "6", backOrigin)
        ));

        if (!allowed) {
            actions.clear();
        }
        if (admin) {
            actions.add(new DialogButton(
                "prank_worlds",
                Component.text(plugin.translator().get(TranslationKey.MENU_PRANK_WORLDS), NexusDialogStyles.PASTEL_GOLD),
                Component.text(plugin.translator().get(TranslationKey.MENU_PRANK_WORLDS_TIP), NexusDialogStyles.DARK_GRAY),
                p -> showWorlds(plugin, p, backOrigin)
            ));
        }

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, DialogNavigation.returning("prank", p -> {
            if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        }));

        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }

    /** Admin picker for {@code pranks.worlds}: "all worlds" first, then one toggle per loaded world. */
    public static void showWorlds(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        if (!plugin.isClientModActive()) {
            Messages.send(player, plugin.translator(), TranslationKey.CLIENTMOD_FEATURE_DISABLED);
            return;
        }
        if (!PermissionTiers.admin(player)) {
            Messages.send(player, plugin.translator(), TranslationKey.CMD_NO_PERMISSION);
            return;
        }
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }
        List<DialogButton> actions = new ArrayList<>();
        actions.add(new DialogButton(
            "worlds_all",
            Component.text(plugin.translator().get(TranslationKey.MENU_PRANK_WORLDS_ALL), NexusDialogStyles.PASTEL_MINT),
            Component.text(plugin.translator().get(TranslationKey.MENU_PRANK_WORLDS_ALL_TIP), NexusDialogStyles.DARK_GRAY),
            p -> {
                p.performCommand("zn prank worlds all");
                showWorlds(plugin, p, backOrigin);
            }
        ));
        for (org.bukkit.World loaded : plugin.getServer().getWorlds()) {
            String world = loaded.getName();
            actions.add(new DialogButton(
                "world_" + world,
                NexusDialogStyles.toggleButtonLabel(world, plugin.config().toolkit().prankAllowedIn(world), plugin.config().colorblindDefault()),
                Component.text(NexusDialogStyles.stripColor(plugin.translator().get(TranslationKey.DIALOG_CLICK_TO_TOGGLE)), NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn prank worlds " + world);
                    showWorlds(plugin, p, backOrigin);
                }
            ));
        }
        Component title = Component.text(plugin.translator().get(TranslationKey.MENU_PRANK_WORLDS), NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(DialogBodyEntry.text(Component.text(
            plugin.translator().get(TranslationKey.MENU_PRANK_WORLDS_TIP), NexusDialogStyles.SOFT_GRAY)));
        DialogButton back = new DialogButton("back",
            Component.text(NexusDialogStyles.stripColor(plugin.translator().get(TranslationKey.DIALOG_BACK)), NexusDialogStyles.SOFT_GRAY),
            Component.empty(),
            p -> show(plugin, p, backOrigin));
        bridge.showMultiAction(player, title, body, actions, back, 2);
    }

    private static void triggerPrank(ZellysNexus plugin, Player sender, @Nullable Player target, String level, DialogOrigin backOrigin) {
        if (target != null) {
            sender.performCommand("zn prank " + target.getName() + " " + level);
        } else {
            sender.performCommand("zn prank " + sender.getName() + " " + level);
        }
        showForTarget(plugin, sender, target, backOrigin);
    }
}
