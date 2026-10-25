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
    private static final String REPOSITORY = "Zaynr-Ecosystem/Zelly-s-Nexus";

    private UpdaterMenuDialog() {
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
        String version = plugin.getDescription().getVersion();
        boolean autoCheck = plugin.config() != null && plugin.config().updater().checkOnBoot();

        Component title = Component.text(
                NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_UPDATER_TITLE)),
                NexusDialogStyles.PASTEL_BLUE,
                TextDecoration.BOLD
        );

        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(
                        NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_UPDATER_BODY, version, autoCheck ? "Enabled" : "Disabled")),
                        NexusDialogStyles.SOFT_GRAY
                ))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
                "check",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_UPDATER_CHECK_BTN)), NexusDialogStyles.PASTEL_MINT),
                Component.text("Query GitHub releases for new updates", NexusDialogStyles.DARK_GRAY),
                p -> {
                    p.sendMessage(Component.text("Checking for updates..."));
                    ThreadRouter.async(plugin, () -> {
                        UpdateChecker.UpdateResult result = UpdateChecker.check(version, REPOSITORY, new GitHubTagSource(REPOSITORY));
                        ThreadRouter.owner(plugin, p, () -> {
                            if (result.status() == UpdateChecker.Status.UPDATE_AVAILABLE) {
                                p.sendMessage(Component.text(t.get(TranslationKey.UPDATE_AVAILABLE, result.latestVersion(), result.url())));
                            } else if (result.status() == UpdateChecker.Status.CHECK_FAILED) {
                                p.sendMessage(Component.text(t.get(TranslationKey.UPDATE_CHECK_FAILED)));
                            } else {
                                p.sendMessage(Component.text(t.get(TranslationKey.UPDATE_UPTODATE, version)));
                            }
                        });
                    });
                }
        ));

        actions.add(new DialogButton(
                "repo",
                Component.text(NexusDialogStyles.stripColor(t.get(TranslationKey.DIALOG_UPDATER_REPO_BTN)), NexusDialogStyles.SOFT_BLUE),
                Component.text("https://github.com/" + REPOSITORY, NexusDialogStyles.DARK_GRAY),
                p -> p.sendMessage(Component.text("https://github.com/" + REPOSITORY))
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
