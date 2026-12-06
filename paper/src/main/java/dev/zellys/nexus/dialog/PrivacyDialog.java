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
import dev.zellys.nexus.permission.PermissionTiers;
import dev.zellys.nexus.privacy.DataSubcommand;
import dev.zellys.nexus.privacy.IpRetention;
import dev.zellys.nexus.text.Messages;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** Admin hub > Player Data. Every button runs a {@code /zn data} command. */
public final class PrivacyDialog {
    private PrivacyDialog() {
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player) {
        if (!player.hasPermission(DataSubcommand.PERMISSION)) {
            Messages.send(player, plugin.translator(), TranslationKey.CMD_NO_PERMISSION);
            return;
        }
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        Runnable reopen = () -> show(plugin, player);
        boolean hasCode = plugin.adminAccess().configured();

        List<DialogButton> actions = new ArrayList<>();
        actions.add(button(t, "purge_ips", TranslationKey.DATA_DIALOG_PURGE, TranslationKey.DATA_DIALOG_PURGE_TIP,
                NexusDialogStyles.PASTEL_MINT, p -> {
                    p.performCommand("zn data purge");
                    reopen.run();
                }));
        if (hasCode) {
            actions.add(button(t, "change_code", TranslationKey.DATA_DIALOG_CHANGE, TranslationKey.DATA_DIALOG_CODE_TIP,
                    NexusDialogStyles.SOFT_BLUE, p -> ask(plugin, bridge, p, TranslationKey.DATA_DIALOG_OLD_CODE, 64,
                            old -> ask(plugin, bridge, p, TranslationKey.DATA_DIALOG_NEW_CODE, 64, fresh -> {
                                p.performCommand("zn data changecode " + old + " " + fresh);
                                reopen.run();
                            }))));
        } else {
            actions.add(button(t, "set_code", TranslationKey.DATA_DIALOG_CODE, TranslationKey.DATA_DIALOG_CODE_TIP,
                    NexusDialogStyles.SOFT_BLUE, p -> ask(plugin, bridge, p, TranslationKey.DATA_DIALOG_NEW_CODE, 64, code -> {
                        p.performCommand("zn data setcode " + code);
                        reopen.run();
                    })));
        }
        actions.add(button(t, "network", TranslationKey.DATA_DIALOG_NETWORK, TranslationKey.DATA_DIALOG_NETWORK_TIP,
                NexusDialogStyles.SOFT_BLUE, p -> {
                    p.performCommand("zn data network");
                    ConfigEditorDialog.showSection(plugin, p, "core", "network.",
                            Component.text(t.get(TranslationKey.DATA_DIALOG_NETWORK), NexusDialogStyles.SOFT_BLUE, TextDecoration.BOLD),
                            () -> show(plugin, p));
                }));
        if (PermissionTiers.admin(player)) {
            actions.add(button(t, "privacy_settings", TranslationKey.DATA_DIALOG_SETTINGS,
                    TranslationKey.DATA_DIALOG_SETTINGS_TIP, NexusDialogStyles.PASTEL_GOLD,
                    p -> {
                        ConfigEditorDialog.showSection(plugin, p, "core", "privacy.",
                                Component.text(t.get(TranslationKey.DATA_DIALOG_SETTINGS), NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD),
                                () -> show(plugin, p));
                    }));
        }
        actions.add(button(t, "delete_player", TranslationKey.DATA_DIALOG_DELETE, TranslationKey.DATA_DIALOG_DELETE_TIP,
                NexusDialogStyles.PASTEL_CORAL, p -> ask(plugin, bridge, p, TranslationKey.DIALOG_AUTHDATA_PLAYER, 36,
                        name -> ask(plugin, bridge, p, TranslationKey.DIALOG_AUTHDATA_CODE, 64,
                                code -> confirmDelete(plugin, bridge, p, name, code)))));

        Component title = Component.text(t.get(TranslationKey.DATA_DIALOG_TITLE), NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD);
        DialogButton exit = DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, p -> AdminMenuDialog.show(plugin, p));
        bridge.showMultiAction(player, title,
                List.of(DialogBodyEntry.text(Component.text(
                        String.format(t.get(TranslationKey.DATA_DIALOG_BODY), IpRetention.days(plugin)), NexusDialogStyles.SOFT_GRAY))),
                actions, exit, 2);
    }

    private static DialogButton button(Translator t, String id, TranslationKey label, TranslationKey tip, TextColor colour,
                                       DialogButton.DialogClickHandler action) {
        return new DialogButton(id, Component.text(t.get(label), colour),
                Component.text(t.get(tip), NexusDialogStyles.DARK_GRAY), action);
    }

    /** One text field; an empty answer, or one with spaces, goes back to the menu. */
    private static void ask(ZellysNexus plugin, DialogBridge bridge, Player player, TranslationKey label, int maxLength,
                            Consumer<String> then) {
        Translator t = plugin.translator();
        DialogButton back = DialogNavigation.backButton(plugin, DialogOrigin.ADMIN_MENU, p -> show(plugin, p));
        bridge.showValueInput(player,
                Component.text(t.get(TranslationKey.DATA_DIALOG_TITLE), NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD),
                List.of(),
                new DialogTextField("value", Component.text(t.get(label), NexusDialogStyles.SOFT_BLUE), "", maxLength,
                        DialogTextField.DEFAULT_WIDTH, t.get(TranslationKey.DIALOG_NEXT)),
                raw -> {
                    String value = raw == null ? "" : raw.strip();
                    if (value.isEmpty() || value.contains(" ")) {
                        show(plugin, player);
                    } else {
                        then.accept(value);
                    }
                },
                back);
    }

    private static void confirmDelete(ZellysNexus plugin, DialogBridge bridge, Player player, String name, String code) {
        Translator t = plugin.translator();
        bridge.showConfirmation(player,
                Component.text(t.get(TranslationKey.DATA_DIALOG_DELETE), NexusDialogStyles.PASTEL_CORAL, TextDecoration.BOLD),
                List.of(Component.text(String.format(t.get(TranslationKey.DATA_DIALOG_CONFIRM), name), NexusDialogStyles.SOFT_GRAY)),
                new DialogButton("confirm_yes", Component.text(t.get(TranslationKey.DIALOG_CONFIRM_YES), NexusDialogStyles.PASTEL_CORAL), null,
                        p -> {
                            bridge.closeDialog(p);
                            p.performCommand("zn data delete " + name + " " + code);
                        }),
                new DialogButton("confirm_no", Component.text(t.get(TranslationKey.DIALOG_CONFIRM_NO), NexusDialogStyles.SOFT_GRAY), null,
                        p -> show(plugin, p)));
    }
}
