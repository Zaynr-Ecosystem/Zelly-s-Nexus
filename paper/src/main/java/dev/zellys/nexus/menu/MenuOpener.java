/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.menu;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.dialog.AdminMenuDialog;
import dev.zellys.nexus.dialog.AntibotDialog;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.IntegrationsDialog;
import dev.zellys.nexus.dialog.ItemEditorDialog;
import dev.zellys.nexus.dialog.JoinMenuDialog;
import dev.zellys.nexus.dialog.TabDialog;
import dev.zellys.nexus.dialog.UpdaterMenuDialog;
import dev.zellys.nexus.dialog.UserMenuDialog;
import dev.zellys.nexus.permission.PermissionTiers;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class MenuOpener {
    private MenuOpener() {
    }

    public static void openUserMenu(@NotNull ZellysNexus plugin, @NotNull Player player, @Nullable String explicitMode) {
        openUserMenu(plugin, player, explicitMode, DialogOrigin.NONE);
    }

    public static void openUserMenu(@NotNull ZellysNexus plugin, @NotNull Player player, @Nullable String explicitMode, @NotNull DialogOrigin origin) {
        UserMenuDialog.show(plugin, player, origin);
    }

    public static void openAdminMenu(@NotNull ZellysNexus plugin, @NotNull Player player, @Nullable String explicitMode) {
        openAdminMenu(plugin, player, explicitMode, DialogOrigin.NONE);
    }

    public static void openAdminMenu(@NotNull ZellysNexus plugin, @NotNull Player player, @Nullable String explicitMode, @NotNull DialogOrigin origin) {
        if (!PermissionTiers.admin(player)) {
            player.sendMessage(plugin.translator().get(TranslationKey.CMD_NO_PERMISSION));
            return;
        }
        AdminMenuDialog.show(plugin, player, origin);
    }

    public static void openJoinMenu(@NotNull ZellysNexus plugin, @NotNull Player player, @Nullable String explicitMode, @NotNull DialogOrigin origin) {
        JoinMenuDialog.show(plugin, player, origin);
    }

    public static void openUpdaterMenu(@NotNull ZellysNexus plugin, @NotNull Player player, @Nullable String explicitMode, @NotNull DialogOrigin origin) {
        UpdaterMenuDialog.show(plugin, player, origin);
    }

    public static void openItemEditorMenu(@NotNull ZellysNexus plugin, @NotNull Player player, @Nullable String explicitMode, @NotNull DialogOrigin origin) {
        ItemEditorDialog.show(plugin, player, origin);
    }

    public static void openAntibotMenu(@NotNull ZellysNexus plugin, @NotNull Player player, @Nullable String explicitMode, @NotNull DialogOrigin origin) {
        AntibotDialog.show(plugin, player, origin);
    }

    public static void openTabMenu(@NotNull ZellysNexus plugin, @NotNull Player player, @Nullable String explicitMode, @NotNull DialogOrigin origin) {
        TabDialog.show(plugin, player, origin);
    }

    public static void openIntegrationsMenu(@NotNull ZellysNexus plugin, @NotNull Player player, @Nullable String explicitMode, @NotNull DialogOrigin origin) {
        IntegrationsDialog.show(plugin, player, origin);
    }
}