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
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.menu.MenuModules;
import dev.zellys.nexus.menu.MenuOpener;
import dev.zellys.nexus.permission.PermissionTiers;
import dev.zellys.nexus.text.Messages;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class AdminMenuDialog {
    private AdminMenuDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player) {
        show(plugin, player, DialogOrigin.NONE);
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogNavigation.forget(player);
        if (!PermissionTiers.admin(player)) {
            Messages.send(player, plugin.translator(), TranslationKey.CMD_NO_PERMISSION);
            return;
        }
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(
            NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN)),
            NexusDialogStyles.PASTEL_CORAL,
            TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
            DialogBodyEntry.text(Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_TIP)), NexusDialogStyles.SOFT_GRAY))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
            "config",
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_CONFIG)), NexusDialogStyles.SOFT_BLUE),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_CONFIG_TIP)), NexusDialogStyles.DARK_GRAY),
            p -> ConfigEditorDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
        ));

        actions.add(new DialogButton(
            "modules",
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MODULES_TITLE)), NexusDialogStyles.PASTEL_MINT),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_MODULES_TIP)), NexusDialogStyles.DARK_GRAY),
            p -> ModulesDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
        ));

        if (player.hasPermission(dev.zellys.nexus.privacy.DataSubcommand.PERMISSION)) {
            actions.add(new DialogButton(
                "data",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DATA_DIALOG_TITLE)), NexusDialogStyles.SOFT_BLUE),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DATA_DIALOG_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> PrivacyDialog.show(plugin, p)
            ));
        }

        if (player.hasPermission(dev.zellys.nexus.screens.ScreensService.PERMISSION)) {
            actions.add(new DialogButton(
                "screens",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_SCREENS_TITLE)), NexusDialogStyles.SOFT_BLUE),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_SCREENS_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> dev.zellys.nexus.screens.ScreensDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
            ));
        }

        if (player.hasPermission(dev.zellys.nexus.text.DeliverySettings.PERMISSION)) {
            actions.add(new DialogButton(
                "messages",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_DELIVERY_TITLE)), NexusDialogStyles.SOFT_BLUE),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_DELIVERY_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> MessageDeliveryDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
            ));
        }

        actions.add(new DialogButton(
            "players",
            Component.text(t.get(TranslationKey.PLAYERS_TITLE), NexusDialogStyles.PASTEL_BLUE),
            Component.text(t.get(TranslationKey.PLAYERS_MENU_TIP, "/zn players"), NexusDialogStyles.DARK_GRAY),
            p -> PlayersDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
        ));

        if (plugin.config() != null && plugin.config().isModuleEnabled("ban")) {
            actions.add(new DialogButton(
                "ban",
                Component.text(t.get(TranslationKey.MODULE_BAN_TITLE), NexusDialogStyles.PASTEL_CORAL),
                Component.text(t.get(TranslationKey.MODULE_BAN_DESC), NexusDialogStyles.DARK_GRAY),
                p -> dev.zellys.nexus.ban.BanDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
            ));
        }

        if (plugin.config() != null && plugin.config().isModuleEnabled("jail")) {
            actions.add(new DialogButton(
                "jail",
                Component.text(t.get(TranslationKey.MODULE_JAIL_TITLE), NexusDialogStyles.PASTEL_CORAL),
                Component.text(t.get(TranslationKey.MODULE_JAIL_DESC), NexusDialogStyles.DARK_GRAY),
                p -> p.performCommand("zn jail")
            ));
        }

        if (plugin.config() != null && plugin.config().isModuleEnabled("antibot")) {
            actions.add(new DialogButton(
                "antibot",
                Component.text(t.get(TranslationKey.MODULE_ANTIBOT_TITLE), NexusDialogStyles.PASTEL_CORAL),
                Component.text(t.get(TranslationKey.MODULE_ANTIBOT_DESC), NexusDialogStyles.DARK_GRAY),
                p -> AntibotDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
            ));
        }

        if (plugin.config() != null && plugin.config().isModuleEnabled("servercontrol")) {
            actions.add(new DialogButton(
                "servercontrol",
                Component.text(t.get(TranslationKey.MODULE_SERVERCONTROL_TITLE), NexusDialogStyles.PASTEL_CORAL),
                Component.text(t.get(TranslationKey.MODULE_SERVERCONTROL_DESC), NexusDialogStyles.DARK_GRAY),
                p -> p.performCommand("zn servercontrol")
            ));
        }

        if (plugin.config() != null && plugin.config().isModuleEnabled("motd")) {
            actions.add(new DialogButton(
                "motd",
                Component.text(t.get(TranslationKey.MODULE_MOTD_TITLE), NexusDialogStyles.SOFT_BLUE),
                Component.text(t.get(TranslationKey.MODULE_MOTD_DESC), NexusDialogStyles.DARK_GRAY),
                p -> p.performCommand("zn motd")
            ));
        }

        if (plugin.config() != null && plugin.config().isModuleEnabled("join")) {
            actions.add(new DialogButton(
                "join",
                Component.text(t.get(TranslationKey.MODULE_JOIN_TITLE), NexusDialogStyles.SOFT_BLUE),
                Component.text(t.get(TranslationKey.MODULE_JOIN_DESC), NexusDialogStyles.DARK_GRAY),
                p -> JoinMenuDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
            ));
        }

        if (plugin.config() != null && plugin.config().isModuleEnabled("tab")) {
            actions.add(new DialogButton(
                "tab",
                Component.text(t.get(TranslationKey.MODULE_TAB_TITLE), NexusDialogStyles.SOFT_BLUE),
                Component.text(t.get(TranslationKey.MODULE_TAB_DESC), NexusDialogStyles.DARK_GRAY),
                p -> TabDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
            ));
        }

        if (plugin.config() != null && plugin.config().isModuleEnabled("inventory")) {
            actions.add(new DialogButton(
                "inventory",
                Component.text(t.get(TranslationKey.MODULE_INVENTORY_TITLE), NexusDialogStyles.SOFT_BLUE),
                Component.text(t.get(TranslationKey.MODULE_INVENTORY_DESC), NexusDialogStyles.DARK_GRAY),
                p -> InventoryDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
            ));
        }

        if (plugin.config() != null && plugin.config().isModuleEnabled("itemedit")) {
            actions.add(new DialogButton(
                "itemedit",
                Component.text(t.get(TranslationKey.MODULE_ITEMEDIT_TITLE), NexusDialogStyles.PASTEL_GOLD),
                Component.text(t.get(TranslationKey.MODULE_ITEMEDIT_DESC), NexusDialogStyles.DARK_GRAY),
                p -> ItemEditorDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
            ));
        }

        if (plugin.config() != null && plugin.config().isModuleEnabled("integrations")) {
            actions.add(new DialogButton(
                "integrations",
                Component.text(t.get(TranslationKey.MODULE_INTEGRATIONS_TITLE), NexusDialogStyles.PASTEL_MINT),
                Component.text(t.get(TranslationKey.MODULE_INTEGRATIONS_DESC), NexusDialogStyles.DARK_GRAY),
                p -> IntegrationsDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
            ));
        }

        if (plugin.config() != null && plugin.config().isModuleEnabled("updater")) {
            actions.add(new DialogButton(
                "updater",
                Component.text(t.get(TranslationKey.MODULE_UPDATER_TITLE), NexusDialogStyles.PASTEL_PURPLE),
                Component.text(t.get(TranslationKey.MODULE_UPDATER_DESC), NexusDialogStyles.DARK_GRAY),
                p -> UpdaterMenuDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
            ));
        }

        if (MenuModules.enabled(plugin, "debug")) {
            actions.add(new DialogButton(
                "diagnostics",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_DEBUG_RUN_ALL)), NexusDialogStyles.PASTEL_MINT),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_DEBUG_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> {
                    bridge.closeDialog(p);
                    p.performCommand("zn debug all");
                }
            ));
            actions.add(new DialogButton(
                "debug",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_DEBUG)), NexusDialogStyles.PASTEL_GOLD),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_DEBUG_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> DebugDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
            ));
        }

        String ftcUrl = plugin.getConfig().getString("links.first-setup-guide", "https://zaynr-ecosystem.github.io/ftc/");
        actions.add(DialogButton.link(
            "ftc",
            Component.text(t.getRaw("guide.open_ftc"), NexusDialogStyles.PASTEL_MINT),
            Component.text(t.getRaw("guide.ftc_open"), NexusDialogStyles.DARK_GRAY),
            ftcUrl,
            p -> p.sendMessage(Component.text(t.getRaw("guide.ftc_link") + " ", NexusDialogStyles.SOFT_GRAY)
                .append(Component.text(t.getRaw("guide.ftc_open"), NexusDialogStyles.PASTEL_MINT)
                    .clickEvent(net.kyori.adventure.text.event.ClickEvent.openUrl(ftcUrl))))
        ));

        actions.add(new DialogButton(
            "about",
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ABOUT)), NexusDialogStyles.SOFT_GRAY),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_CLICK_TO_OPEN)), NexusDialogStyles.DARK_GRAY),
            p -> AboutDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
        ));

        actions.add(new DialogButton(
            "reload",
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_RELOAD)), NexusDialogStyles.PASTEL_CORAL),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_RELOAD_TIP)), NexusDialogStyles.DARK_GRAY),
            p -> bridge.showConfirmation(p,
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_RELOAD)), NexusDialogStyles.PASTEL_CORAL, TextDecoration.BOLD),
                List.of(Component.text(t.get(TranslationKey.MENU_ADMIN_RELOAD_CONFIRM), NexusDialogStyles.SOFT_GRAY)),
                new DialogButton("confirm_reload",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_RELOAD)), NexusDialogStyles.PASTEL_CORAL),
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_RELOAD_TIP)), NexusDialogStyles.DARK_GRAY),
                    c -> {
                        plugin.reloadConfiguration();
                        Messages.send(c, t, TranslationKey.CMD_RELOAD_DONE);
                        bridge.closeDialog(c);
                    }),
                DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, c -> show(plugin, c, backOrigin)))
        ));

        boolean guardPresent = plugin.getServer().getPluginManager().getPlugin("ZellysGuard") != null;
        boolean blockProtPresent = plugin.getServer().getPluginManager().getPlugin("BlockProtReloaded") != null;
        if (guardPresent || blockProtPresent) {
            actions.add(new DialogButton("section_connected",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_CONNECTED)), NexusDialogStyles.PASTEL_GOLD),
                Component.empty(), p -> { }));
        }
        if (guardPresent) {
            actions.add(new DialogButton(
                "connected_guard",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_CONNECTED_GUARD)), NexusDialogStyles.PASTEL_MINT),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_CONNECTED_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> {
                    dev.zellys.nexus.integration.MenuOrigins.mark(p.getUniqueId(), "zn admin");
                    p.performCommand("zg admin");
                }
            ));
        }
        if (blockProtPresent) {
            actions.add(new DialogButton(
                "connected_blockprot",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_CONNECTED_BLOCKPROT)), NexusDialogStyles.PASTEL_MINT),
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_CONNECTED_TIP)), NexusDialogStyles.DARK_GRAY),
                p -> p.performCommand("bp admin")
            ));
        }

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ROOT_MENU) {
                MenuOpener.openUserMenu(plugin, p);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, dev.zellys.nexus.dialog.DialogChrome.framed(plugin.translator(), TranslationKey.MENU_ADMIN, org.bukkit.Material.COMMAND_BLOCK, body), actions, exit, 2);
    }
}
