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
package dev.zellys.nexus.menu;

import dev.zellys.nexus.text.Messages;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.dialog.AdminMenuDialog;
import dev.zellys.nexus.dialog.AntibotDialog;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.ItemEditorDialog;
import dev.zellys.nexus.dialog.UserMenuDialog;
import dev.zellys.nexus.permission.PermissionTiers;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class MenuOpener {
    private MenuOpener() {
    }

    public static void openUserMenu(@NotNull ZellysNexus plugin, @NotNull Player player) {
        openUserMenu(plugin, player, DialogOrigin.NONE);
    }

    public static void openUserMenu(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin origin) {
        UserMenuDialog.show(plugin, player, origin);
    }

    public static void openAdminMenu(@NotNull ZellysNexus plugin, @NotNull Player player) {
        openAdminMenu(plugin, player, DialogOrigin.NONE);
    }

    public static void openAdminMenu(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin origin) {
        if (!PermissionTiers.admin(player)) {
            Messages.send(player, plugin.translator(), TranslationKey.CMD_NO_PERMISSION);
            return;
        }
        AdminMenuDialog.show(plugin, player, origin);
    }

    public static void openItemEditorMenu(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin origin) {
        ItemEditorDialog.show(plugin, player, origin);
    }

    public static void openAntibotMenu(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin origin) {
        AntibotDialog.show(plugin, player, origin);
    }

    public static void openChatMenu(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin origin) {
        dev.zellys.nexus.dialog.ChatDialog.show(plugin, player, origin);
    }
}