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

        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(
                        NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_INT_BODY)),
                        NexusDialogStyles.SOFT_GRAY
                ))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
                "perms",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_INT_PERMS_LOOKUP)), NexusDialogStyles.SOFT_BLUE),
                Component.text("Inspect player permissions and primary group", NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn int perms " + p.getName());
                }
        ));

        actions.add(new DialogButton(
                "bedrock",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_INT_BEDROCK_LOOKUP)), NexusDialogStyles.PASTEL_PURPLE),
                Component.text("Check Geyser and Floodgate player protocol", NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.performCommand("zn int bedrock " + p.getName());
                }
        ));

        boolean papiInstalled = Bukkit.getServer() != null && Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
        actions.add(new DialogButton(
                "papi",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_INT_PAPI_LOOKUP)),
                        papiInstalled ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.PASTEL_CORAL),
                Component.text("PlaceholderAPI: " + (papiInstalled ? "Installed & Active" : "Not Found"), NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.sendMessage(Component.text("PlaceholderAPI: " + (papiInstalled ? "Installed & Active" : "Not Found")));
                }
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ADMIN_MENU) {
                MenuOpener.openAdminMenu(plugin, p, null);
            } else if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }
}
