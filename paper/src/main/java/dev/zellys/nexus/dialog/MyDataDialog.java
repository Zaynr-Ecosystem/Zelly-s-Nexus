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
import dev.zellys.nexus.auth.AuthModule;
import dev.zellys.nexus.auth.AuthService;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.privacy.PlayerEraser;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** Main menu > My data. Every button runs a {@code /zn mydata} command, so menu and command stay the same. */
public final class MyDataDialog {
    private MyDataDialog() {
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            player.performCommand("zn mydata view");
            return;
        }
        Translator t = plugin.translator();
        List<DialogButton> actions = new ArrayList<>();
        actions.add(new DialogButton("export", Component.text(t.get(TranslationKey.DIALOG_MYDATA_EXPORT), NexusDialogStyles.PASTEL_MINT),
                Component.text(t.get(TranslationKey.DIALOG_MYDATA_EXPORT_TIP), NexusDialogStyles.DARK_GRAY), p -> {
                    p.performCommand("zn mydata export");
                    show(plugin, p);
                }));
        actions.add(new DialogButton("view", Component.text(t.get(TranslationKey.MYDATA_HEADER), NexusDialogStyles.SOFT_BLUE),
                Component.text(t.get(TranslationKey.MYDATA_FOOTER), NexusDialogStyles.DARK_GRAY), p -> {
                    p.performCommand("zn mydata view");
                    show(plugin, p);
                }));
        actions.add(new DialogButton("delete", Component.text(t.get(TranslationKey.DIALOG_MYDATA_DELETE), NexusDialogStyles.PASTEL_CORAL),
                Component.text(t.get(TranslationKey.DIALOG_MYDATA_DELETE_TIP), NexusDialogStyles.DARK_GRAY),
                p -> askDelete(plugin, bridge, p)));
        Component title = Component.text(t.get(TranslationKey.DIALOG_MYDATA_TITLE), NexusDialogStyles.PASTEL_MINT, TextDecoration.BOLD);
        DialogButton exit = DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> UserMenuDialog.show(plugin, p, DialogOrigin.NONE));
        bridge.showMultiAction(player, title,
                List.of(DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_MYDATA_BODY), NexusDialogStyles.SOFT_GRAY))),
                actions, exit, 1);
    }

    /** An account holder types the password first; the confirmation is red and runs the same command. */
    private static void askDelete(ZellysNexus plugin, DialogBridge bridge, Player player) {
        Translator t = plugin.translator();
        AuthService auth = PlayerEraser.authService(plugin.getDataFolder().toPath());
        boolean account = auth != null && auth.hasAccount(player.getUniqueId());
        DialogButton back = DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> show(plugin, p));
        if (!account) {
            confirm(plugin, bridge, player, "confirm", back);
            return;
        }
        bridge.showValueInput(player,
                Component.text(t.get(TranslationKey.DIALOG_MYDATA_DELETE), NexusDialogStyles.PASTEL_CORAL, TextDecoration.BOLD),
                List.of(),
                new DialogTextField("password", Component.text(t.get(TranslationKey.DIALOG_MYDATA_PASSWORD), NexusDialogStyles.SOFT_BLUE), "",
                        Math.max(32, auth.security().maxPasswordLength()), DialogTextField.DEFAULT_WIDTH, t.get(TranslationKey.DIALOG_NEXT)),
                raw -> {
                    String password = raw == null ? "" : raw.strip();
                    if (password.isEmpty() || password.contains(" ")) {
                        show(plugin, player);
                    } else {
                        confirm(plugin, bridge, player, password, back);
                    }
                },
                back);
    }

    private static void confirm(ZellysNexus plugin, DialogBridge bridge, Player player, String argument, DialogButton back) {
        Translator t = plugin.translator();
        DialogButton yes = new DialogButton("delete_yes",
                Component.text(t.get(TranslationKey.DIALOG_MYDATA_DELETE_YES), NexusDialogStyles.PASTEL_CORAL), null,
                DialogActionGuard.onceClick("mydata:delete", p -> {
                    bridge.closeDialog(p);
                    p.performCommand("zn mydata delete " + argument);
                }));
        bridge.showConfirmation(player,
                Component.text(t.get(TranslationKey.DIALOG_MYDATA_DELETE), NexusDialogStyles.PASTEL_CORAL, TextDecoration.BOLD),
                List.of(Component.text(t.get(TranslationKey.DIALOG_MYDATA_DELETE_BODY), NexusDialogStyles.SOFT_GRAY)), yes, back);
    }
}
