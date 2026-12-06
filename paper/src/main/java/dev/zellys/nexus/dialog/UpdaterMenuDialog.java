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

import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.common.translation.Tone;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.common.update.GitHubTagSource;
import dev.zellys.nexus.common.update.UpdateChecker;
import dev.zellys.nexus.menu.MenuOpener;
import dev.zellys.nexus.thread.ThreadRouter;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class UpdaterMenuDialog {

    private UpdaterMenuDialog() {
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player) {
        show(plugin, player, DialogOrigin.NONE);
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        if (!player.hasPermission("zn.admin")) {
            return;
        }
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        String version = plugin.getPluginMeta().getVersion();
        boolean autoCheck = plugin.config() != null && plugin.config().updater().checkOnBoot();

        Component title = Component.text(
                NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_UPDATER_TITLE)),
                NexusDialogStyles.PASTEL_BLUE,
                TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(
                        NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_UPDATER_BODY, version, t.get(autoCheck ? TranslationKey.STATE_ENABLED : TranslationKey.STATE_DISABLED))),
                        NexusDialogStyles.SOFT_GRAY
                ))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
                "check",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_UPDATER_CHECK_BTN)), NexusDialogStyles.PASTEL_MINT),
                Component.text(t.get(TranslationKey.MENU_UPDATER_CHECK_TIP), NexusDialogStyles.DARK_GRAY),
                p -> {
                    ThreadRouter.async(plugin, () -> {
                        UpdateChecker.UpdateResult result = UpdateChecker.check(version, repository(plugin), new GitHubTagSource(repository(plugin)));
                        ThreadRouter.owner(plugin, p, () -> {
                            if (result.status() == UpdateChecker.Status.UPDATE_AVAILABLE) {
                                Messages.send(p, t, TranslationKey.UPDATE_AVAILABLE, result.latestVersion(), result.url());
                            } else if (result.status() == UpdateChecker.Status.CHECK_FAILED) {
                                plugin.getLogger().fine(t.get(TranslationKey.UPDATE_CHECK_FAILED));
                            } else {
                                Messages.send(p, t, TranslationKey.UPDATE_UPTODATE, version);
                            }
                        });
                    });
                }
        ));

        actions.add(new DialogButton(
                "repo",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_UPDATER_REPO_BTN)), NexusDialogStyles.SOFT_BLUE),
                Component.text("https://github.com/" + repository(plugin), NexusDialogStyles.DARK_GRAY),
                p -> p.sendMessage(Messages.raw("https://github.com/" + repository(plugin), Tone.INFO))
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (backOrigin == DialogOrigin.ADMIN_MENU) {
                MenuOpener.openAdminMenu(plugin, p);
            } else if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });

        bridge.showMultiAction(player, title, dev.zellys.nexus.dialog.DialogChrome.framed(plugin.translator(), TranslationKey.DIALOG_UPDATER_TITLE, org.bukkit.Material.CLOCK, body), dev.zellys.nexus.dialog.DialogChrome.withSettings(plugin, player, "updater", actions, () -> show(plugin, player, backOrigin)), exit, 2);
    }

    private static String repository(ZellysNexus plugin) {
        var config = plugin.config();
        return config == null || config.updater() == null
                ? dev.zellys.nexus.config.NexusConfig.UpdaterSettings.DEFAULT_REPOSITORY
                : config.updater().repository();
    }
}
