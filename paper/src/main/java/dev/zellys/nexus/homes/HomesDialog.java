/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.homes;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogBodyEntry;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogNavigation;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.DialogTextField;
import dev.zellys.nexus.dialog.NexusDialogStyles;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class HomesDialog {
    private HomesDialog() {
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull HomesService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.HOMES_DIALOG_TITLE), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);

        Map<String, HomeRecord> homes = service.getHomes(player.getUniqueId());
        int max = service.getMaxHomes(player);

        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.HOMES_DIALOG_BODY), NexusDialogStyles.SOFT_GRAY)),
                DialogBodyEntry.text(Component.text("Homes: " + homes.size() + "/" + max, NexusDialogStyles.PASTEL_GOLD))
        );

        List<DialogButton> actions = new ArrayList<>();

        for (HomeRecord home : homes.values()) {
            actions.add(new DialogButton(
                    "home_" + home.name(),
                    Component.text(home.name(), NexusDialogStyles.PASTEL_MINT),
                    Component.text(String.format("%.0f, %.0f, %.0f in %s", home.x(), home.y(), home.z(), home.world()), NexusDialogStyles.DARK_GRAY),
                    p -> {
                        bridge.closeDialog(p);
                        service.teleportToHome(p, home);
                    }
            ));
        }

        actions.add(new DialogButton(
                "set_home",
                Component.text(t.get(TranslationKey.HOMES_BTN_SET), NexusDialogStyles.PASTEL_GOLD),
                Component.text("Create new home at current position", NexusDialogStyles.DARK_GRAY),
                p -> showSetPrompt(plugin, p, service, origin)
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, origin, bridge::closeDialog);
        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }

    public static void showSetPrompt(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull HomesService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            player.sendMessage(plugin.translator().get(TranslationKey.CMD_USAGE, "/sethome <name>"));
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.HOMES_BTN_SET), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);
        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text("Enter a name for your new home:", NexusDialogStyles.SOFT_GRAY))
        );

        DialogTextField field = DialogTextField.of("home_name", Component.text("Home Name"), "home");

        bridge.showValueInput(player, title, body, field, input -> {
            if (input != null && !input.isBlank()) {
                String name = input.trim();
                boolean set = service.setHome(player, name);
                if (set) {
                    player.sendMessage(t.get(TranslationKey.HOMES_SET_SUCCESS, name));
                } else {
                    int max = service.getMaxHomes(player);
                    player.sendMessage(t.get(TranslationKey.HOMES_LIMIT_REACHED, service.getHomes(player.getUniqueId()).size(), max));
                }
            }
            show(plugin, player, service, origin);
        }, new DialogButton("back", Component.text(t.get(TranslationKey.DIALOG_BACK)), null, p -> show(plugin, p, service, origin)));
    }
}
