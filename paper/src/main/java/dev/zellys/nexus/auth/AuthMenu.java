/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
 */
package dev.zellys.nexus.auth;

import dev.zellys.nexus.antibot.AntibotMenu;
import dev.zellys.nexus.antibot.AntibotModule;
import dev.zellys.nexus.antibot.AntibotService;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogScreen;
import dev.zellys.nexus.dialog.PaperDialogs;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import java.util.Objects;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public final class AuthMenu {
    private AuthMenu() {
    }

    public static void show(Translator translator, AuthService service, Server server, Player player) {
        show(translator, service, server, player, null);
    }

    public static void show(Translator translator, AuthService service, Server server, Player player, @Nullable Runnable back) {
        if (!service.isAuthed(player.getUniqueId(), AuthModule.address(player))) {
            AuthForm.show(translator, service, player);
            return;
        }

        Runnable self = () -> show(translator, service, server, player, back);
        DialogScreen screen = DialogScreen.create(translator, TranslationKey.DIALOG_AUTH_MENU_TITLE)
                .header(TranslationKey.DIALOG_AUTH_STATUS_BODY, player.getName())
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2);

        screen.button(TranslationKey.DIALOG_AUTH_CHANGE_PW_BTN, DialogPalette.SOFT_BLUE, TranslationKey.DIALOG_AUTH_CHANGE_PW_TIP,
                view -> showChangePassword(translator, service, server, player, self));

        screen.button(TranslationKey.DIALOG_AUTH_EMAIL_BTN, DialogPalette.SOFT_BLUE, TranslationKey.DIALOG_AUTH_EMAIL_TIP,
                view -> showEmail(translator, service, server, player, self));

        screen.button(TranslationKey.DIALOG_AUTH_TOTP_BTN, DialogPalette.SOFT_BLUE, TranslationKey.DIALOG_AUTH_TOTP_TIP,
                view -> {
                    player.performCommand("zn auth totp setup");
                    show(translator, service, server, player, back);
                });

        screen.button(TranslationKey.DIALOG_AUTH_PIN_BTN, DialogPalette.SOFT_BLUE, TranslationKey.DIALOG_AUTH_PIN_TIP,
                view -> showPin(translator, service, server, player, self));

        screen.button(PaperDialogs.toggle(translator, TranslationKey.AUTH_REMEMBER_ON, service.isRemembered(player.getUniqueId()), view -> {
            boolean current = service.isRemembered(player.getUniqueId());
            player.performCommand("zn auth remember " + (current ? "off" : "on"));
            show(translator, service, server, player, back);
        }));

        AntibotService antibot = AntibotModule.getService();
        if (antibot != null && AntibotModule.getCommand() != null && AntibotModule.getCommand().canUse(player)) {
            screen.button(TranslationKey.DIALOG_AUTH_ANTIBOT_BTN, DialogPalette.PASTEL_MINT, TranslationKey.DIALOG_AUTH_ANTIBOT_TIP,
                    view -> AntibotMenu.show(translator, antibot, player, self));
        }

        screen.button(TranslationKey.DIALOG_AUTH_LOGOUT_BTN, DialogPalette.PASTEL_CORAL, TranslationKey.DIALOG_AUTH_LOGOUT_TIP,
                view -> player.performCommand("zn auth logout"));

        screen.back(back);
        screen.open(player);
    }

    private static void showChangePassword(Translator translator, AuthService service, Server server, Player player, @Nullable Runnable back) {
        PaperDialogs.Button submit = new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_CHANGE_PW_BTN, DialogPalette.PASTEL_MINT),
                view -> {
                    String oldPw = Objects.requireNonNullElse(view.getText("old_pw"), "").strip();
                    String newPw = Objects.requireNonNullElse(view.getText("new_pw"), "").strip();
                    if (!oldPw.isEmpty() && !newPw.isEmpty()) {
                        player.performCommand("zn auth changepassword " + oldPw + " " + newPw);
                    }
                    if (back != null) {
                        back.run();
                    }
                });

        DialogScreen.create(translator, TranslationKey.DIALOG_AUTH_CHANGE_PW_BTN)
                .header(TranslationKey.DIALOG_AUTH_STATUS_BODY, player.getName())
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2)
                .input(DialogInput.text("old_pw", PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_OLD_PW, DialogPalette.SOFT_BLUE)).maxLength(64).build())
                .input(DialogInput.text("new_pw", PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_NEW_PW, DialogPalette.SOFT_BLUE)).maxLength(64).build())
                .button(submit)
                .back(back, TranslationKey.DIALOG_AUTH_MENU_TITLE)
                .open(player);
    }

    private static void showEmail(Translator translator, AuthService service, Server server, Player player, @Nullable Runnable back) {
        String current = service.getEmail(player.getUniqueId());
        PaperDialogs.Button submit = new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_EMAIL_BTN, DialogPalette.PASTEL_MINT),
                view -> {
                    String email = Objects.requireNonNullElse(view.getText("email"), "").strip();
                    if (!email.isEmpty()) {
                        player.performCommand("zn auth email add " + email);
                    }
                    if (back != null) {
                        back.run();
                    }
                });

        DialogScreen.create(translator, TranslationKey.DIALOG_AUTH_EMAIL_BTN)
                .header(TranslationKey.DIALOG_AUTH_EMAIL_BODY, current != null ? current : translator.get(TranslationKey.STATE_NONE))
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2)
                .input(DialogInput.text("email", PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_EMAIL_INPUT, DialogPalette.SOFT_BLUE)).maxLength(128).build())
                .button(submit)
                .back(back, TranslationKey.DIALOG_AUTH_MENU_TITLE)
                .open(player);
    }

    private static void showPin(Translator translator, AuthService service, Server server, Player player, @Nullable Runnable back) {
        PaperDialogs.Button submit = new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_PIN_BTN, DialogPalette.PASTEL_MINT),
                view -> {
                    String pin = Objects.requireNonNullElse(view.getText("pin"), "").strip();
                    if (!pin.isEmpty()) {
                        player.performCommand("zn auth pin " + pin);
                    }
                    if (back != null) {
                        back.run();
                    }
                });

        DialogScreen.create(translator, TranslationKey.DIALOG_AUTH_PIN_BTN)
                .header(TranslationKey.DIALOG_AUTH_STATUS_BODY, player.getName())
                .hint(TranslationKey.DIALOG_HINT_CHOOSE)
                .columns(2)
                .input(DialogInput.text("pin", PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_PIN_INPUT, DialogPalette.SOFT_BLUE)).maxLength(16).build())
                .button(submit)
                .back(back, TranslationKey.DIALOG_AUTH_MENU_TITLE)
                .open(player);
    }
}
