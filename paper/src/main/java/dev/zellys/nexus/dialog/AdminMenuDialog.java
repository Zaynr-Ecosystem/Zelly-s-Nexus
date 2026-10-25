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
import dev.zellys.nexus.menu.MenuModules;
import dev.zellys.nexus.menu.MenuOpener;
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
            "reload",
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_RELOAD)), NexusDialogStyles.PASTEL_MINT),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_RELOAD_TIP)), NexusDialogStyles.DARK_GRAY),
            p -> {
                boolean restart = plugin.reloadConfiguration();
                p.sendMessage(Component.text("Zelly's Nexus configuration reloaded" + (restart ? " (restart recommended)" : "")));
                bridge.closeDialog(p);
            }
        ));

        boolean debugEnabled = MenuModules.enabled(plugin, "debug");
        actions.add(new DialogButton(
            "debug",
            Component.text(
                NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_DEBUG)) + (debugEnabled ? "" : " (off)"),
                debugEnabled ? NexusDialogStyles.PASTEL_GOLD : NexusDialogStyles.DARK_GRAY
            ),
            Component.text(
                debugEnabled
                    ? NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_DEBUG_TIP))
                    : t.get(TranslationKey.CMD_MODULE_DISABLED, "debug"),
                NexusDialogStyles.DARK_GRAY
            ),
            p -> {
                if (!debugEnabled) {
                    p.sendMessage(MenuModules.disabled(plugin, "debug"));
                    return;
                }
                DebugDialog.show(plugin, p, DialogOrigin.ADMIN_MENU);
            }
        ));

        actions.add(new DialogButton(
            "config",
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_CONFIG)), NexusDialogStyles.SOFT_BLUE),
            Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MENU_ADMIN_CONFIG_TIP)), NexusDialogStyles.DARK_GRAY),
            p -> ConfigEditorDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
        ));

        if (plugin.config() != null && plugin.config().isModuleEnabled("updater")) {
            actions.add(new DialogButton(
                "updater",
                Component.text("Update Checker", NexusDialogStyles.PASTEL_PURPLE),
                Component.text("Check for new version updates", NexusDialogStyles.DARK_GRAY),
                p -> UpdaterMenuDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
            ));
        }

        if (plugin.config() != null && plugin.config().isModuleEnabled("antibot")) {
            actions.add(new DialogButton(
                "antibot",
                Component.text("Antibot Protection", NexusDialogStyles.PASTEL_CORAL),
                Component.text("Manage panic mode and connection filters", NexusDialogStyles.DARK_GRAY),
                p -> AntibotDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
            ));
        }

        if (plugin.config() != null && plugin.config().isModuleEnabled("integrations")) {
            actions.add(new DialogButton(
                "integrations",
                Component.text("Integrations", NexusDialogStyles.PASTEL_MINT),
                Component.text("Inspect LuckPerms, Geyser, and PAPI hooks", NexusDialogStyles.DARK_GRAY),
                p -> IntegrationsDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
            ));
        }

        if (plugin.config() != null && plugin.config().isModuleEnabled("join")) {
            actions.add(new DialogButton(
                "join",
                Component.text("Join & Welcome", NexusDialogStyles.SOFT_BLUE),
                Component.text("Configure welcome messages and join stats", NexusDialogStyles.DARK_GRAY),
                p -> JoinMenuDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
            ));
        }

        if (plugin.config() != null && plugin.config().isModuleEnabled("tab")) {
            actions.add(new DialogButton(
                "tab",
                Component.text("Tablist & Nametags", NexusDialogStyles.SOFT_BLUE),
                Component.text("Manage tab formatting and player prefixes", NexusDialogStyles.DARK_GRAY),
                p -> TabDialog.show(plugin, p, DialogOrigin.ADMIN_MENU)
            ));
        }

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ROOT_MENU) {
                MenuOpener.openUserMenu(plugin, p, null);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }
}
