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

        boolean bpPresent = Bukkit.getPluginManager().getPlugin("BlockProt") != null || Bukkit.getPluginManager().getPlugin("BlockProtReloaded") != null;
        boolean guardPresent = Bukkit.getPluginManager().getPlugin("ZellysGuard") != null;

        List<Component> body = List.of(
            Component.text("Zelly's Nexus v" + plugin.getDescription().getVersion(), NexusDialogStyles.SOFT_BLUE),
            Component.text("Authors: " + String.join(", ", plugin.getDescription().getAuthors()), NexusDialogStyles.SOFT_GRAY),
            Component.text("Server: " + Bukkit.getName() + " (" + Bukkit.getVersion() + ")", NexusDialogStyles.SOFT_GRAY),
            Component.text("Zelly's Guard: " + (guardPresent ? "Active" : "Not installed"), guardPresent ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.SOFT_GRAY),
            Component.text("BlockProt Reloaded: " + (bpPresent ? "Active" : "Recommended for container locks"), bpPresent ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.PASTEL_GOLD)
        );

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showNotice(player, title, body, exit);
    }
}
