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

import dev.zellys.nexus.common.translation.Tone;

import dev.zellys.nexus.text.Messages;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.menu.MenuOpener;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class IntegrationsDialog {
    private IntegrationsDialog() {
    }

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
                NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_INT_TITLE)),
                NexusDialogStyles.PASTEL_MINT,
                TextDecoration.BOLD
        );

        List<String> econ = new ArrayList<>();
        for (String name : List.of("Vault", "EssentialsX", "CMI", "ShopGUIPlus", "EconomyShopGUI", "ChestShop", "PlayerShops", "QuickShop-Hikari", "Towny")) {
            if (plugin.getServer().getPluginManager().getPlugin(name) != null) {
                econ.add(name);
            }
        }
        String econLine = econ.isEmpty()
                ? t.get(TranslationKey.DIALOG_INT_ECONOMY_NONE)
                : t.get(TranslationKey.DIALOG_INT_ECONOMY, String.join(", ", econ));
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(
                        NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_INT_BODY)),
                        NexusDialogStyles.SOFT_GRAY
                )),
                DialogBodyEntry.text(Component.text(NexusDialogStyles.stripColor(econLine), NexusDialogStyles.SOFT_BLUE))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
                "perms",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_INT_PERMS_LOOKUP)), NexusDialogStyles.SOFT_BLUE),
                Component.text(t.get(TranslationKey.DIALOG_INT_PERMS_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn integrations perms " + p.getName());
                }
        ));

        actions.add(new DialogButton(
                "bedrock",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_INT_BEDROCK_LOOKUP)), NexusDialogStyles.PASTEL_PURPLE),
                Component.text(t.get(TranslationKey.DIALOG_INT_BEDROCK_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn integrations bedrock " + p.getName());
                }
        ));

        boolean discord = dev.zellys.nexus.config.ModuleFlags.get(plugin, "integrations", "discordsrv.enabled", false);
        actions.add(new DialogButton(
                "discord",
                NexusDialogStyles.toggleButtonLabel(t.get(TranslationKey.DIALOG_INT_DISCORD), discord),
                Component.text(t.get(TranslationKey.DIALOG_INT_DISCORD_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn integrations discord " + (discord ? "off" : "on"));
                    show(plugin, p, backOrigin);
                }
        ));

        actions.add(pluginStatusButton("papi", "PlaceholderAPI", TranslationKey.DIALOG_INT_PAPI_LOOKUP, t));
        actions.add(pluginStatusButton("guard", "ZellysGuard", TranslationKey.DIALOG_INT_GUARD_LOOKUP, t));
        actions.add(pluginStatusButton("multiverse", "Multiverse-Core", TranslationKey.DIALOG_INT_MULTIVERSE_LOOKUP, t));

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ADMIN_MENU) {
                MenuOpener.openAdminMenu(plugin, p);
            } else if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, dev.zellys.nexus.dialog.DialogChrome.framed(plugin.translator(), TranslationKey.DIALOG_INT_TITLE, org.bukkit.Material.COMPARATOR, body), dev.zellys.nexus.dialog.DialogChrome.withSettings(plugin, player, "integrations", actions, () -> show(plugin, player, backOrigin)), exit, 2);
    }

    private static DialogButton pluginStatusButton(String id, String pluginName, TranslationKey labelKey, Translator t) {
        boolean installed = Bukkit.getServer() != null
                && Bukkit.getPluginManager() != null
                && Bukkit.getPluginManager().getPlugin(pluginName) != null;
        String statusText = pluginName + ": " + t.get(installed ? TranslationKey.STATUS_FOUND : TranslationKey.STATUS_NOT_FOUND);
        return new DialogButton(
                id,
                Component.text(NexusDialogStyles.stripColor(t.get(labelKey)),
                        installed ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.PASTEL_CORAL),
                Component.text(statusText, NexusDialogStyles.DARK_GRAY),
                p -> p.sendMessage(Messages.raw(statusText, installed ? Tone.INFO : Tone.ERROR))
        );
    }
}
