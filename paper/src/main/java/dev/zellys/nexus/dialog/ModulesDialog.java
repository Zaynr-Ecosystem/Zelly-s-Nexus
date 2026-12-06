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
import dev.zellys.nexus.setup.ModulesOverview;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;

/** The modules by group with their state in words and colour; admins also get Enable all and the config editor. */
public final class ModulesDialog {
    private ModulesDialog() {
    }

    public static void show(ZellysNexus plugin, Player player, DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        List<ModulesOverview.Section> sections = ModulesOverview.sections(t, plugin.config()::isModuleEnabled);
        boolean admin = PermissionTiers.admin(player);
        List<DialogBodyEntry> body = new ArrayList<>();
        body.add(DialogBodyEntry.text(Component.text(NexusDialogStyles.stripColor(
                t.get(TranslationKey.MODULES_HEADER, ModulesOverview.on(sections), ModulesOverview.total(sections))),
                NexusDialogStyles.PASTEL_GOLD)));
        for (ModulesOverview.Section section : sections) {
            body.add(DialogBodyEntry.text(Component.text(NexusDialogStyles.stripColor(t.get(section.group().title())),
                    NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD)));
            for (ModulesOverview.Row row : section.rows()) {
                String state = NexusDialogStyles.stripColor(t.get(row.on() ? TranslationKey.STATUS_ON : TranslationKey.STATUS_OFF));
                body.add(DialogBodyEntry.text(Component.text("  " + row.title() + ": ", NexusDialogStyles.SOFT_GRAY)
                        .append(Component.text(state, row.on() ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.PASTEL_CORAL))
                        .append(Component.text(" - " + row.description(), NexusDialogStyles.SOFT_GRAY))));
            }
        }
        body.add(DialogBodyEntry.text(Component.text(NexusDialogStyles.stripColor(
                t.get(admin ? TranslationKey.MODULES_FOOTER_ADMIN : TranslationKey.MODULES_FOOTER_PLAYER)),
                NexusDialogStyles.SOFT_GRAY)));

        DialogButton exit = DialogNavigation.backButton(plugin, origin, p -> {
            if (origin == DialogOrigin.ADMIN_MENU) {
                dev.zellys.nexus.menu.MenuOpener.openAdminMenu(plugin, p);
            } else if (origin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });
        List<DialogButton> actions = new ArrayList<>();
        if (admin) {
            actions.add(new DialogButton("enable_all",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MODULES_ENABLE_ALL)), NexusDialogStyles.PASTEL_MINT),
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MODULES_ENABLE_ALL_TIP)), NexusDialogStyles.SOFT_GRAY),
                    p -> SetupDialog.showEnableAll(plugin, p, () -> show(plugin, p, origin))));
            actions.add(new DialogButton("configure",
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MODULES_CONFIGURE)), NexusDialogStyles.SOFT_BLUE),
                    Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MODULES_CONFIGURE_TIP)), NexusDialogStyles.SOFT_GRAY),
                    p -> ConfigEditorDialog.show(plugin, p, DialogOrigin.NONE)));
        }
        bridge.showMultiAction(player, Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.MODULES_TITLE)),
                NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD), body, actions, exit, 1);
    }
}
