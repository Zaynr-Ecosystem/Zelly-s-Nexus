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
package dev.zellys.nexus.economy;

import dev.zellys.nexus.text.Messages;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogBodyEntry;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogChrome;
import dev.zellys.nexus.dialog.DialogFormField;
import dev.zellys.nexus.dialog.DialogNavigation;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.DialogUnavailable;
import dev.zellys.nexus.dialog.NexusDialogStyles;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class EconomyDialog {
    static final String FIELD_PLAYER = "player";
    static final String FIELD_AMOUNT = "amount";

    private EconomyDialog() {
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull EconomyService service, @NotNull EconomyCommands commands) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        if (dev.zellys.nexus.OnlinePlayers.listed(player)) {
            service.createAccount(player.getUniqueId(), player.getName());
        }
        String balance = service.format(service.balance(player.getUniqueId()), t.activeLanguage());
        List<DialogBodyEntry> body = List.of(
            DialogChrome.breadcrumb(t, TranslationKey.ECONOMY_DIALOG_TITLE),
            DialogChrome.icon(Material.GOLD_INGOT, t.get(TranslationKey.ECONOMY_DIALOG_BODY, balance))
        );
        List<DialogButton> actions = new ArrayList<>();
        if (player.hasPermission(EconomyCommands.PERM_PAY)) {
            actions.add(new DialogButton("pay",
                Component.text(t.get(TranslationKey.ECONOMY_DIALOG_PAY), NexusDialogStyles.PASTEL_MINT),
                Component.text(t.get(TranslationKey.ECONOMY_DIALOG_PAY_DESC), NexusDialogStyles.DARK_GRAY),
                p -> showPay(plugin, p, service, commands)));
            boolean accepts = service.acceptsPay(player.getUniqueId());
            actions.add(new DialogButton("paytoggle",
                Component.text(t.get(TranslationKey.ECONOMY_DIALOG_PAYTOGGLE, t.get(accepts ? TranslationKey.STATE_ENABLED : TranslationKey.STATE_DISABLED)),
                    accepts ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.PASTEL_CORAL),
                Component.text(t.get(TranslationKey.ECONOMY_DIALOG_PAYTOGGLE_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    commands.togglePay(p, !accepts);
                    show(plugin, p, service, commands);
                }));
        }
        if (player.hasPermission(EconomyCommands.PERM_TOP)) {
            actions.add(new DialogButton("baltop",
                Component.text(t.get(TranslationKey.ECONOMY_DIALOG_TOP), NexusDialogStyles.PASTEL_GOLD),
                Component.text(t.get(TranslationKey.ECONOMY_DIALOG_TOP_DESC), NexusDialogStyles.DARK_GRAY),
                p -> {
                    bridge.closeDialog(p);
                    p.performCommand("zn baltop");
                }));
        }
        DialogButton exit = DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU,
            p -> dev.zellys.nexus.dialog.UserMenuDialog.show(plugin, p, DialogOrigin.NONE));
        bridge.showMultiAction(player, title(t), body, DialogChrome.withSettings(plugin, player, "economy", actions, () -> show(plugin, player, service, commands)), exit, 2);
    }

    static List<String> payTargets(@NotNull Player player) {
        return Bukkit.getOnlinePlayers().stream()
            .filter(p -> !p.getUniqueId().equals(player.getUniqueId()) && player.canSee(p))
            .map(Player::getName).sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    static void showPay(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull EconomyService service, @NotNull EconomyCommands commands) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        Translator t = plugin.translator();
        if (bridge == null) {
            Messages.send(player, t, TranslationKey.ECONOMY_USAGE_PAY);
            return;
        }
        List<String> targets = payTargets(player);
        if (targets.isEmpty()) {
            Messages.send(player, t, TranslationKey.ECONOMY_NO_PLAYERS);
            show(plugin, player, service, commands);
            return;
        }
        String balance = service.format(service.balance(player.getUniqueId()), t.activeLanguage());
        List<DialogFormField> fields = List.of(
            new DialogFormField.Dropdown(FIELD_PLAYER, Component.text(t.get(TranslationKey.ECONOMY_FIELD_PLAYER)),
                targets.stream().map(n -> new DialogFormField.Option(n, Component.text(n))).toList(), targets.get(0)),
            new DialogFormField.Text(FIELD_AMOUNT, Component.text(t.get(TranslationKey.ECONOMY_FIELD_AMOUNT)), "", 24)
        );
        bridge.showForm(player, title(t),
            List.of(DialogBodyEntry.text(Component.text(t.get(TranslationKey.ECONOMY_DIALOG_BODY, balance), NexusDialogStyles.SOFT_GRAY))),
            fields,
            Component.text(t.get(TranslationKey.ECONOMY_DIALOG_SEND), NexusDialogStyles.PASTEL_MINT),
            values -> {
                commands.pay(player, values.choice(FIELD_PLAYER), values.text(FIELD_AMOUNT));
                show(plugin, player, service, commands);
            },
            DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> show(plugin, p, service, commands)));
    }

    private static Component title(Translator t) {
        return Component.text(t.get(TranslationKey.ECONOMY_DIALOG_TITLE), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
    }
}
