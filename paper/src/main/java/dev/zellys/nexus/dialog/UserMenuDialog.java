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
import dev.zellys.nexus.command.MenuRegistry;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.menu.MenuModules;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class UserMenuDialog {
    private UserMenuDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player) {
        show(plugin, player, DialogOrigin.NONE);
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogNavigation.forget(player);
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

        List<String> extras = new ArrayList<>();
        Map<String, MenuRegistry.MenuEntry> registered = new LinkedHashMap<>();
        if (plugin.znCommand() != null) {
            for (MenuRegistry.MenuEntry entry : plugin.znCommand().menuRegistry().entries()) {
                if (entry.visible().test(player)) {
                    registered.put(entry.id(), entry);
                    extras.add(entry.id());
                }
            }
        }
        boolean admin = player.hasPermission("zn.admin");
        boolean prank = plugin.isClientModActive() && MenuModules.enabled(plugin, "toolkit") && player.hasPermission("zn.toolkit.prank");
        List<String> ids = HubCatalog.entries(plugin.config()::isModuleEnabled, player::hasPermission, admin, prank, extras);

        List<DialogButton> actions = new ArrayList<>();
        for (String id : ids) {
            DialogButton button = switch (id) {
                case "teleport" -> hubButton(t, id, TranslationKey.MENU_TELEPORT, TranslationKey.MENU_TELEPORT_TIP,
                    NexusDialogStyles.SOFT_BLUE, p -> TeleportDialog.show(plugin, p, DialogOrigin.ROOT_MENU));
                case "homes" -> plugin.homes() == null ? null : hubButton(t, id, TranslationKey.DIALOG_ROOT_HOMES,
                    TranslationKey.DIALOG_ROOT_HOMES_TIP, NexusDialogStyles.PASTEL_MINT,
                    p -> dev.zellys.nexus.homes.HomesDialog.show(plugin, p, plugin.homes(), DialogOrigin.ROOT_MENU));
                case "warps" -> plugin.warps() == null ? null : hubButton(t, id, TranslationKey.DIALOG_ROOT_WARPS,
                    TranslationKey.DIALOG_ROOT_WARPS_TIP, NexusDialogStyles.PASTEL_BLUE,
                    p -> dev.zellys.nexus.warps.WarpsDialog.show(plugin, p, plugin.warps(), DialogOrigin.ROOT_MENU));
                case "clans" -> plugin.clans() == null ? null : new DialogButton("clans",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_CLANS)), NexusDialogStyles.PASTEL_MINT),
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_CLANS_TIP)), NexusDialogStyles.SOFT_GRAY),
                    p -> dev.zellys.nexus.clans.ClanMenu.show(plugin, plugin.clans(), p, () -> show(plugin, p, DialogOrigin.NONE)));
                case "players" -> new DialogButton(
                    id,
                    Component.text(t.get(TranslationKey.PLAYERS_TITLE), NexusDialogStyles.PASTEL_BLUE),
                    Component.text(t.get(TranslationKey.PLAYERS_MENU_TIP, "/zn players"), NexusDialogStyles.SOFT_GRAY),
                    p -> PlayersDialog.show(plugin, p, DialogOrigin.ROOT_MENU));
                case "chat" -> new DialogButton("chat",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_CHAT)), NexusDialogStyles.PASTEL_GOLD),
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_CHAT_TIP)), NexusDialogStyles.SOFT_GRAY),
                    p -> ChatDialog.show(plugin, p, DialogOrigin.ROOT_MENU));
                case "toolkit" -> hubButton(t, id, TranslationKey.DIALOG_ROOT_TOOLKIT, TranslationKey.DIALOG_ROOT_TOOLKIT_TIP,
                    NexusDialogStyles.SOFT_BLUE, p -> ToolkitDialog.show(plugin, p, DialogOrigin.ROOT_MENU));
                case "auth" -> new DialogButton("auth",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_AUTH)), NexusDialogStyles.PASTEL_PURPLE),
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_ROOT_AUTH_TIP)), NexusDialogStyles.SOFT_GRAY),
                    p -> AuthDialog.show(plugin, p, DialogOrigin.ROOT_MENU));
                case "about" -> hubButton(t, id, TranslationKey.MENU_ABOUT, TranslationKey.DIALOG_CLICK_TO_OPEN,
                    NexusDialogStyles.SOFT_BLUE, p -> AboutDialog.show(plugin, p, DialogOrigin.ROOT_MENU));
                case "modules" -> hubButton(t, id, TranslationKey.DIALOG_ROOT_MODULES, TranslationKey.DIALOG_ROOT_MODULES_TIP,
                    NexusDialogStyles.PASTEL_MINT, p -> ModulesDialog.show(plugin, p, DialogOrigin.ROOT_MENU));
                case "prank" -> new DialogButton("prank",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_PRANK)), NexusDialogStyles.PASTEL_CORAL),
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_PRANK_TIP)), NexusDialogStyles.SOFT_GRAY),
                    p -> PrankDialog.show(plugin, p, DialogOrigin.ROOT_MENU));
                case "admin" -> hubButton(t, id, TranslationKey.MENU_ADMIN, TranslationKey.MENU_ADMIN_TIP,
                    NexusDialogStyles.PASTEL_CORAL, p -> dev.zellys.nexus.menu.MenuOpener.openAdminMenu(plugin, p));
                default -> {
                    MenuRegistry.MenuEntry entry = registered.get(id);
                    yield entry == null ? null : new DialogButton(
                        entry.id(),
                        entry.label().apply(player).colorIfAbsent(NexusDialogStyles.PASTEL_GOLD),
                        Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_CLICK_TO_OPEN)), NexusDialogStyles.SOFT_GRAY),
                        entry.opener()::accept);
                }
            };
            if (button != null) {
                actions.add(button);
            }
        }

        TranslationKey bodyKey = HubCatalog.featureCount(ids) > 0 ? TranslationKey.DIALOG_ROOT_BODY
            : admin ? TranslationKey.DIALOG_ROOT_BODY_EMPTY_ADMIN : TranslationKey.DIALOG_ROOT_BODY_EMPTY;
        List<DialogBodyEntry> body = List.of(
            DialogChrome.breadcrumb(t),
            DialogChrome.icon(Material.NETHER_STAR, t.get(bodyKey))
        );

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> bridge.closeDialog(p));

        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }

    private static DialogButton hubButton(Translator t, String id, TranslationKey label, TranslationKey tip,
                                          TextColor color, DialogButton.DialogClickHandler open) {
        return new DialogButton(
            id,
            Component.text(NexusDialogStyles.stripColor(t.get(label)), color),
            Component.text(NexusDialogStyles.stripColor(t.get(tip)), NexusDialogStyles.SOFT_GRAY),
            open);
    }
}
