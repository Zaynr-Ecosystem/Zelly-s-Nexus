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
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class SocialDialog {
    static final String FIELD_PLAYER = "player";
    static final String FIELD_TEXT = "text";

    private SocialDialog() {
    }

    public static boolean available(@NotNull Player player) {
        return ToolkitDialog.canUse(player, "afk") || ToolkitDialog.canUse(player, "mail")
            || ToolkitDialog.canUse(player, "nick") || ToolkitDialog.canUse(player, "seen");
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        Runnable self = () -> show(plugin, player, back);
        List<DialogButton> actions = new ArrayList<>();
        if (ToolkitDialog.canUse(player, "afk")) {
            actions.add(button(t, "afk", TranslationKey.SOCIAL_AFK, TranslationKey.SOCIAL_AFK_DESC, NexusDialogStyles.PASTEL_BLUE, p -> {
                p.performCommand("zn toolkit afk");
                self.run();
            }));
        }
        if (ToolkitDialog.canUse(player, "mail")) {
            actions.add(button(t, "mail_read", TranslationKey.SOCIAL_MAIL_READ, TranslationKey.SOCIAL_MAIL_READ_DESC, NexusDialogStyles.PASTEL_MINT, p -> {
                bridge.closeDialog(p);
                p.performCommand("zn toolkit mail read");
            }));
            actions.add(button(t, "mail_send", TranslationKey.SOCIAL_MAIL_SEND, TranslationKey.SOCIAL_MAIL_SEND_DESC, NexusDialogStyles.PASTEL_GOLD,
                p -> form(plugin, bridge, p, TranslationKey.SOCIAL_MAIL_SEND, List.of(
                    text(t, FIELD_PLAYER, TranslationKey.SOCIAL_FIELD_PLAYER, 16),
                    text(t, FIELD_TEXT, TranslationKey.SOCIAL_FIELD_MESSAGE, 200)),
                    v -> "zn toolkit mail send " + clean(v.text(FIELD_PLAYER)) + " " + clean(v.text(FIELD_TEXT)), self)));
            actions.add(button(t, "mail_clear", TranslationKey.SOCIAL_MAIL_CLEAR, TranslationKey.SOCIAL_MAIL_CLEAR_DESC, NexusDialogStyles.SOFT_GRAY,
                p -> bridge.showConfirmation(p,
                    title(t, TranslationKey.SOCIAL_MAIL_CLEAR),
                    List.of(Component.text(t.get(TranslationKey.SOCIAL_MAIL_CLEAR_CONFIRM), NexusDialogStyles.SOFT_GRAY)),
                    button(t, "confirm_mail_clear", TranslationKey.SOCIAL_MAIL_CLEAR, TranslationKey.DIALOG_CONFIRM_IRREVERSIBLE, NexusDialogStyles.PASTEL_CORAL,
                        DialogActionGuard.onceClick("social:mail_clear", c -> {
                            c.performCommand("zn toolkit mail clear");
                            self.run();
                        })),
                    DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, c -> self.run()))));
        }
        if (ToolkitDialog.canUse(player, "nick")) {
            actions.add(button(t, "nick", TranslationKey.SOCIAL_NICK, TranslationKey.SOCIAL_NICK_DESC, NexusDialogStyles.PASTEL_PURPLE,
                p -> form(plugin, bridge, p, TranslationKey.SOCIAL_NICK, List.of(text(t, FIELD_TEXT, TranslationKey.SOCIAL_FIELD_NICK, 32)),
                    v -> ("zn toolkit nick " + clean(v.text(FIELD_TEXT))).trim(), self)));
        }
        if (ToolkitDialog.canUse(player, "seen")) {
            actions.add(button(t, "seen", TranslationKey.SOCIAL_SEEN, TranslationKey.SOCIAL_SEEN_DESC, NexusDialogStyles.SOFT_BLUE,
                p -> form(plugin, bridge, p, TranslationKey.SOCIAL_SEEN, List.of(text(t, FIELD_PLAYER, TranslationKey.SOCIAL_FIELD_PLAYER, 16)),
                    v -> "zn toolkit seen " + clean(v.text(FIELD_PLAYER)), self)));
        }
        List<DialogBodyEntry> body = List.of(
            DialogChrome.breadcrumb(t, TranslationKey.SOCIAL_DIALOG_TITLE),
            DialogChrome.icon(Material.WRITABLE_BOOK, t.get(TranslationKey.SOCIAL_DIALOG_BODY)));
        DialogButton exit = DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> back.run());
        bridge.showMultiAction(player, title(t, TranslationKey.SOCIAL_DIALOG_TITLE), body, actions, exit, 2);
    }

    static @NotNull String clean(@NotNull String raw) {
        return raw.replaceAll("[\\r\\n\\u00a7/]", " ").trim().replaceAll(" +", " ");
    }

    private static void form(ZellysNexus plugin, DialogBridge bridge, Player player, TranslationKey titleKey, List<DialogFormField> fields,
                             java.util.function.Function<DialogFormValues, String> command, Runnable self) {
        Translator t = plugin.translator();
        bridge.showForm(player, title(t, titleKey), DialogChrome.framed(t, titleKey, org.bukkit.Material.WRITABLE_BOOK, List.of(DialogBodyEntry.text(title(t, titleKey)))), fields,
            Component.text(t.get(TranslationKey.SOCIAL_SUBMIT), NexusDialogStyles.PASTEL_MINT),
            values -> {
                player.performCommand(command.apply(values));
                self.run();
            },
            DialogNavigation.backButton(plugin, DialogOrigin.ROOT_MENU, p -> self.run()));
    }

    private static DialogFormField text(Translator t, String key, TranslationKey label, int max) {
        return new DialogFormField.Text(key, Component.text(t.get(label)), "", max);
    }

    private static DialogButton button(Translator t, String id, TranslationKey label, TranslationKey tip, TextColor color, DialogButton.DialogClickHandler handler) {
        return new DialogButton(id, Component.text(t.get(label), color), Component.text(t.get(tip), NexusDialogStyles.DARK_GRAY), handler);
    }

    private static Component title(Translator t, TranslationKey key) {
        return Component.text(t.get(key), NexusDialogStyles.SOFT_BLUE, TextDecoration.BOLD);
    }
}
