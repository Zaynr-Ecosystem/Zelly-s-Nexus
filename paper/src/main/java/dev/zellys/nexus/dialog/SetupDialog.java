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
import dev.zellys.nexus.boot.SetupNotice;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.permission.PermissionTiers;
import dev.zellys.nexus.setup.SetupModules;
import dev.zellys.nexus.setup.SetupState;
import dev.zellys.nexus.text.Messages;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;

/** Enable all: switches every module on at once; only auth, which changes how players join, asks for a confirmation first. */
public final class SetupDialog {
    private SetupDialog() {
    }

    /** Auth is the one module that needs a confirmation, and only while it is still off. */
    public static boolean needsConfirmation(boolean authOn) {
        return !authOn;
    }

    public static void showEnableAll(ZellysNexus plugin, Player player, Runnable back) {
        if (!PermissionTiers.admin(player)) {
            Messages.send(player, plugin.translator(), TranslationKey.CMD_ADMIN_REQUIRES);
            return;
        }
        if (!needsConfirmation(plugin.config().isModuleEnabled("auth"))) {
            enableAll(plugin, player, back);
            return;
        }
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        List<DialogBodyEntry> body = new ArrayList<>();
        body.add(text(t.get(TranslationKey.SETUP_ALL_BODY, NexusConfig.MODULE_IDS.size())));
        body.add(text(t.get(TranslationKey.SETUP_ALL_AUTH)));
        List<DialogButton> actions = List.of(new DialogButton(
                "all_apply",
                Component.text(strip(t.get(TranslationKey.SETUP_ALL_APPLY)), NexusDialogStyles.PASTEL_CORAL),
                tip(t.get(TranslationKey.SETUP_ALL_APPLY_TIP)),
                p -> enableAll(plugin, p, back)));
        DialogButton cancel = new DialogButton(
                "all_cancel",
                Component.text(strip(t.get(TranslationKey.SETUP_ALL_CANCEL)), NexusDialogStyles.SOFT_GRAY),
                null,
                p -> back.run());
        bridge.showMultiAction(player, title(t, TranslationKey.SETUP_ALL_TITLE), body, actions, cancel, 1);
    }

    private static void enableAll(ZellysNexus plugin, Player player, Runnable back) {
        Translator t = plugin.translator();
        List<String> changed = SetupModules.enable(plugin, NexusConfig.MODULE_IDS);
        if (changed == null) {
            Messages.send(player, t, TranslationKey.SETUP_SAVE_FAILED);
            back.run();
            return;
        }
        plugin.reloadConfiguration();
        if (changed.isEmpty()) {
            Messages.send(player, t, TranslationKey.SETUP_ALL_NOTHING);
        } else {
            Messages.send(player, t, TranslationKey.SETUP_ALL_DONE_FULL, changed.size());
        }
        if (changed.contains("auth")) {
            AuthModule.keepSignedIn(player);
            Messages.send(player, t, TranslationKey.SETUP_AUTH_NOTICE);
        }
        SetupState.load(plugin).markCompleted();
        SetupNotice.refresh(plugin);
        back.run();
    }

    private static String strip(String value) {
        return NexusDialogStyles.stripColor(value);
    }

    private static Component title(Translator t, TranslationKey key) {
        return Component.text(strip(t.get(key)), NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD);
    }

    private static DialogBodyEntry text(String value) {
        return DialogBodyEntry.text(Component.text(strip(value), NexusDialogStyles.SOFT_GRAY));
    }

    private static Component tip(String value) {
        return Component.text(strip(value), NexusDialogStyles.SOFT_GRAY);
    }
}
