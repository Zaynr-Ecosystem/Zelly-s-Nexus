/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.dialog;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import dev.zellys.nexus.menu.MenuModules;
import dev.zellys.nexus.menu.MenuOpener;

public final class UserMenuDialog {
    private UserMenuDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player) {
        show(plugin, player, DialogOrigin.NONE);
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(
            NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_TITLE)),
            NexusDialogStyles.PASTEL_BLUE,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_BODY)), NexusDialogStyles.SOFT_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();

        if (plugin.config().isModuleEnabled("toolkit")) {
            actions.add(new DialogButton(
                "toolkit",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_TOOLKIT)), NexusDialogStyles.SOFT_BLUE),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_TOOLKIT_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> ToolkitDialog.show(plugin, p, DialogOrigin.ROOT_MENU)
            ));
            actions.add(new DialogButton(
                "teleport",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_TELEPORT)), NexusDialogStyles.SOFT_BLUE),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_TELEPORT_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> TeleportDialog.show(plugin, p, DialogOrigin.ROOT_MENU)
            ));
        }

        if (plugin.config().isModuleEnabled("clans")) {
            actions.add(new DialogButton(
                "clans",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_CLANS)), NexusDialogStyles.PASTEL_MINT),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_CLANS_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> ClansDialog.show(plugin, p, DialogOrigin.ROOT_MENU)
            ));
        }

        if (plugin.config().isModuleEnabled("chat")) {
            actions.add(new DialogButton(
                "chat",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_CHAT)), NexusDialogStyles.PASTEL_GOLD),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_CHAT_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> ChatDialog.show(plugin, p, DialogOrigin.ROOT_MENU)
            ));
        }

        if (plugin.config().isModuleEnabled("auth")) {
            actions.add(new DialogButton(
                "auth",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_AUTH)), NexusDialogStyles.PASTEL_PURPLE),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_AUTH_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> AuthDialog.show(plugin, p, DialogOrigin.ROOT_MENU)
            ));
        }

        if (plugin.config().isModuleEnabled("inventory")) {
            actions.add(new DialogButton(
                "inventory",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_INVENTORY)), NexusDialogStyles.SOFT_BLUE),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_INVENTORY_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> InventoryDialog.show(plugin, p, DialogOrigin.ROOT_MENU)
            ));
        }

        if (plugin.config().isModuleEnabled("itemedit") && player.hasPermission("zn.itemedit.use")) {
            actions.add(new DialogButton(
                "itemedit",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_ITEMEDIT)), NexusDialogStyles.PASTEL_GOLD),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_ITEMEDIT_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> ItemEditorDialog.show(plugin, p, DialogOrigin.ROOT_MENU)
            ));
        }

        if (MenuModules.enabled(plugin, "toolkit") && player.hasPermission("zn.toolkit.prank")) {
            actions.add(new DialogButton(
                "prank",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_PRANK)), NexusDialogStyles.PASTEL_CORAL),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_PRANK_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> PrankDialog.show(plugin, p, DialogOrigin.ROOT_MENU)
            ));
        }

        if (MenuModules.guardEnabled()) {
            actions.add(new DialogButton(
                "guard",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_GUARD)), NexusDialogStyles.PASTEL_GOLD),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_GUARD_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> {
                    bridge.closeDialog(p);
                    p.performCommand("zg");
                }
            ));
        }

        if (player.hasPermission("zn.admin")) {
            actions.add(new DialogButton(
                "config",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_CONFIG)), NexusDialogStyles.PASTEL_GOLD),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_CONFIG_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> ConfigEditorDialog.show(plugin, p, DialogOrigin.ROOT_MENU)
            ));
        }

        actions.add(new DialogButton(
            "about",
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ABOUT)), NexusDialogStyles.SOFT_GRAY),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_CLICK_TO_OPEN)), NexusDialogStyles.DARK_GRAY),
            p -> AboutDialog.show(plugin, p, DialogOrigin.ROOT_MENU)
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> bridge.closeDialog(p));

        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }
}
