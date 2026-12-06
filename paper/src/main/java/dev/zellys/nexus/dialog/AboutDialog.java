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
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class AboutDialog {
    private AboutDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Component title = Component.text(
            plugin.translator().get(TranslationKey.MENU_ABOUT),
            NexusDialogStyles.PASTEL_BLUE,
            TextDecoration.BOLD
        );

        dev.zellys.nexus.common.translation.Translator t = plugin.translator();
        org.bukkit.plugin.PluginManager pm = Bukkit.getPluginManager();
        boolean bpPresent = pm.getPlugin("BlockProt") != null || pm.getPlugin("BlockProtReloaded") != null;
        boolean guardPresent = pm.getPlugin("ZellysGuard") != null;
        dev.zellys.nexus.BuildInfo build = dev.zellys.nexus.BuildInfo.load();
        String maintainer = plugin.getConfig().getString("links.maintainer", "Zar");

        List<Component> body = new java.util.ArrayList<>(List.of(
            Component.text(t.getRaw("about.maintainer").formatted(maintainer), NexusDialogStyles.PASTEL_GOLD),
            Component.text(t.getRaw("about.plugin_version").formatted(plugin.getPluginMeta().getVersion()), NexusDialogStyles.SOFT_BLUE),
            Component.text(t.getRaw("about.build").formatted(build.compiled()), NexusDialogStyles.SOFT_GRAY),
            Component.text(t.get(TranslationKey.ABOUT_SERVER, Bukkit.getName(), Bukkit.getVersion()), NexusDialogStyles.SOFT_GRAY),
            Component.text(t.get(DialogBridgeFactory.isPaperDialogAvailable() ? TranslationKey.ABOUT_DIALOGS_AVAILABLE : TranslationKey.ABOUT_DIALOGS_MISSING), NexusDialogStyles.SOFT_GRAY),
            Component.text(t.getRaw("about.mojang_notice"), NexusDialogStyles.SOFT_GRAY),
            Component.empty(),
            Component.text(t.getRaw("about.integrations"), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD),
            Component.text(t.get(TranslationKey.ABOUT_ECOSYSTEM_GUARD, t.get(guardPresent ? TranslationKey.ABOUT_ACTIVE : TranslationKey.ABOUT_NOT_INSTALLED)), guardPresent ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.SOFT_GRAY),
            Component.text(t.get(TranslationKey.ABOUT_ECOSYSTEM_BLOCKPROT, t.get(bpPresent ? TranslationKey.ABOUT_ACTIVE : TranslationKey.ABOUT_RECOMMENDED_BP)), bpPresent ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.PASTEL_GOLD)
        ));
        for (String other : plugin.getConfig().getStringList("about.detected-integrations")) {
            org.bukkit.plugin.Plugin found = pm.getPlugin(other);
            if (found != null && found.isEnabled()) {
                body.add(Component.text(t.getRaw("about.integration_line").formatted(found.getName(), t.getRaw("about.detected")), NexusDialogStyles.PASTEL_MINT));
            }
        }

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ADMIN_MENU) {
                dev.zellys.nexus.menu.MenuOpener.openAdminMenu(plugin, p);
            } else if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showNotice(player, title, body, exit);
    }
}
