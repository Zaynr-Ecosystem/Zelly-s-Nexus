/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.thor;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogBodyEntry;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogButton;
import dev.zellys.nexus.dialog.DialogNavigation;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.NexusDialogStyles;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class ThorDialog {
    private ThorDialog() {
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull ThorService service, @NotNull DialogOrigin origin) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        Component title = Component.text(t.get(TranslationKey.THOR_DIALOG_TITLE), NexusDialogStyles.PASTEL_BLUE, TextDecoration.BOLD);

        List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.THOR_DIALOG_BODY), NexusDialogStyles.SOFT_GRAY)),
                DialogBodyEntry.text(Component.text("Safe: " + (service.isSafeMode() ? "[v] ON" : "[x] OFF") + " | Fire: " + (service.isFire() ? "[v] ON" : "[x] OFF") + " | Dmg: " + service.damage() + " | Strikes: " + service.strikeCount(), NexusDialogStyles.PASTEL_GOLD))
        );

        List<DialogButton> actions = new ArrayList<>();

        actions.add(new DialogButton(
                "safe",
                Component.text(t.get(TranslationKey.THOR_BTN_SAFE_MODE) + ": " + (service.isSafeMode() ? "Disable" : "Enable"), service.isSafeMode() ? NexusDialogStyles.PASTEL_CORAL : NexusDialogStyles.PASTEL_MINT),
                Component.text("Toggle visual-only vs lethal damage", NexusDialogStyles.DARK_GRAY),
                p -> {
                    boolean next = !service.isSafeMode();
                    service.setSafeMode(next);
                    p.sendMessage(t.get(next ? TranslationKey.THOR_SAFE_ENABLED : TranslationKey.THOR_SAFE_DISABLED));
                    show(plugin, p, service, origin);
                }
        ));

        actions.add(new DialogButton(
                "fire",
                Component.text(t.get(TranslationKey.THOR_BTN_FIRE) + ": " + (service.isFire() ? "Disable" : "Enable"), service.isFire() ? NexusDialogStyles.PASTEL_GOLD : NexusDialogStyles.SOFT_GRAY),
                Component.text("Toggle fire ignition at strike location", NexusDialogStyles.DARK_GRAY),
                p -> {
                    boolean next = !service.isFire();
                    service.setFire(next);
                    p.sendMessage(t.get(next ? TranslationKey.THOR_FIRE_ENABLED : TranslationKey.THOR_FIRE_DISABLED));
                    show(plugin, p, service, origin);
                }
        ));

        actions.add(new DialogButton(
                "damage",
                Component.text(t.get(TranslationKey.THOR_BTN_DAMAGE) + ": " + service.damage() + " HP", NexusDialogStyles.PASTEL_GOLD),
                Component.text("Cycle lethal damage amount (2, 5, 10, 20)", NexusDialogStyles.DARK_GRAY),
                p -> {
                    double current = service.damage();
                    double next = current >= 20.0 ? 2.0 : (current >= 10.0 ? 20.0 : (current >= 5.0 ? 10.0 : 5.0));
                    service.setDamage(next);
                    show(plugin, p, service, origin);
                }
        ));

        actions.add(new DialogButton(
                "count",
                Component.text(t.get(TranslationKey.THOR_BTN_COUNT) + ": " + service.strikeCount(), NexusDialogStyles.SOFT_BLUE),
                Component.text("Cycle strike count (1, 2, 3, 5, 10)", NexusDialogStyles.DARK_GRAY),
                p -> {
                    int current = service.strikeCount();
                    int next = current >= 10 ? 1 : (current >= 5 ? 10 : (current >= 3 ? 5 : (current >= 2 ? 3 : 2)));
                    service.setStrikeCount(next);
                    show(plugin, p, service, origin);
                }
        ));

        actions.add(new DialogButton(
                "strike",
                Component.text(t.get(TranslationKey.THOR_BTN_STRIKE_CURSOR), NexusDialogStyles.PASTEL_CORAL),
                Component.text("Strike block under cursor now", NexusDialogStyles.DARK_GRAY),
                p -> {
                    boolean struck = service.strikeCursor(p, service.strikeCount());
                    if (struck) {
                        p.sendMessage(t.get(TranslationKey.THOR_STRUCK_CURSOR, service.strikeCount()));
                    } else {
                        p.sendMessage(t.get(TranslationKey.THOR_NO_TARGET));
                    }
                    show(plugin, p, service, origin);
                }
        ));

        DialogButton exit = DialogNavigation.backButton(plugin, origin, bridge::closeDialog);
        bridge.showMultiAction(player, title, body, actions, exit, 2);
    }
}
