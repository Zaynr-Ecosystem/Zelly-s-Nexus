/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/VictorGugug/Zelly-s-Nexus>.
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
import dev.zellys.nexus.dialog.PaperDialogs;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.bukkit.Server;
import org.bukkit.entity.Player;

final class AuthMenu {
    private AuthMenu() {
    }

    static void show(Translator translator, AuthService service, Server server, Player player) {
        if (!service.isAuthed(player.getUniqueId(), AuthModule.address(player))) {
            AuthForm.show(translator, service, player);
            return;
        }

        List<PaperDialogs.Button> buttons = new ArrayList<>();

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_CHANGE_PW_BTN, DialogPalette.SOFT_BLUE),
                view -> showChangePassword(translator, service, server, player)));

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_EMAIL_BTN, DialogPalette.SOFT_BLUE),
                view -> showEmail(translator, service, server, player)));

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_TOTP_BTN, DialogPalette.SOFT_BLUE),
                view -> {
                    player.performCommand("zn auth totp setup");
                    show(translator, service, server, player);
                }));

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_PIN_BTN, DialogPalette.SOFT_BLUE),
                view -> showPin(translator, service, server, player)));

        buttons.add(PaperDialogs.toggle(translator, TranslationKey.AUTH_REMEMBER_ON, service.isRemembered(player.getUniqueId()), view -> {
            boolean current = service.isRemembered(player.getUniqueId());
            player.performCommand("zn auth remember " + (current ? "off" : "on"));
            show(translator, service, server, player);
        }));

        AntibotService antibot = AntibotModule.getService();
        if (antibot != null && (player.hasPermission("zn.antibot") || player.hasPermission("zn.auth.admin"))) {
            buttons.add(new PaperDialogs.Button(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_ANTIBOT_BTN, DialogPalette.PASTEL_MINT),
                    view -> AntibotMenu.show(translator, antibot, player)));
        } else {
            buttons.add(PaperDialogs.Button.blank());
        }

        buttons.add(new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_LOGOUT_BTN, DialogPalette.PASTEL_CORAL),
                view -> player.performCommand("zn auth logout")));

        while (buttons.size() % PaperDialogs.COLUMNS != 0) {
            buttons.add(PaperDialogs.Button.blank());
        }
        buttons.add(PaperDialogs.Button.blank());
        buttons.add(PaperDialogs.close(translator));
        buttons.add(PaperDialogs.Button.blank());

        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_AUTH_MENU_TITLE),
                List.of(PaperDialogs.text(translator, TranslationKey.DIALOG_AUTH_STATUS_BODY, player.getName())),
                List.of(),
                buttons,
                PaperDialogs.COLUMNS);
    }

    private static void showChangePassword(Translator translator, AuthService service, Server server, Player player) {
        PaperDialogs.Button submit = new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_CHANGE_PW_BTN, DialogPalette.PASTEL_MINT),
                view -> {
                    String oldPw = Objects.requireNonNullElse(view.getText("old_pw"), "").strip();
                    String newPw = Objects.requireNonNullElse(view.getText("new_pw"), "").strip();
                    if (!oldPw.isEmpty() && !newPw.isEmpty()) {
                        player.performCommand("zn auth changepassword " + oldPw + " " + newPw);
                    }
                    show(translator, service, server, player);
                });

        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_AUTH_CHANGE_PW_BTN),
                List.of(PaperDialogs.text(translator, TranslationKey.DIALOG_AUTH_STATUS_BODY, player.getName())),
                List.of(
                        DialogInput.text("old_pw", PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_OLD_PW, DialogPalette.SOFT_BLUE)).maxLength(64).build(),
                        DialogInput.text("new_pw", PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_NEW_PW, DialogPalette.SOFT_BLUE)).maxLength(64).build()),
                List.of(submit, PaperDialogs.close(translator)),
                2);
    }

    private static void showEmail(Translator translator, AuthService service, Server server, Player player) {
        String current = service.getEmail(player.getUniqueId());
        PaperDialogs.Button submit = new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_EMAIL_BTN, DialogPalette.PASTEL_MINT),
                view -> {
                    String email = Objects.requireNonNullElse(view.getText("email"), "").strip();
                    if (!email.isEmpty()) {
                        player.performCommand("zn auth email add " + email);
                    }
                    show(translator, service, server, player);
                });

        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_AUTH_EMAIL_BTN),
                List.of(PaperDialogs.text(translator, TranslationKey.DIALOG_AUTH_STATUS_BODY, current != null ? current : "None")),
                List.of(DialogInput.text("email", PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_EMAIL_INPUT, DialogPalette.SOFT_BLUE)).maxLength(128).build()),
                List.of(submit, PaperDialogs.close(translator)),
                2);
    }

    private static void showPin(Translator translator, AuthService service, Server server, Player player) {
        PaperDialogs.Button submit = new PaperDialogs.Button(
                PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_PIN_BTN, DialogPalette.PASTEL_MINT),
                view -> {
                    String pin = Objects.requireNonNullElse(view.getText("pin"), "").strip();
                    if (!pin.isEmpty()) {
                        player.performCommand("zn auth pin " + pin);
                    }
                    show(translator, service, server, player);
                });

        PaperDialogs.open(player,
                PaperDialogs.title(translator, TranslationKey.DIALOG_AUTH_PIN_BTN),
                List.of(PaperDialogs.text(translator, TranslationKey.DIALOG_AUTH_STATUS_BODY, player.getName())),
                List.of(DialogInput.text("pin", PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_PIN_INPUT, DialogPalette.SOFT_BLUE)).maxLength(16).build()),
                List.of(submit, PaperDialogs.close(translator)),
                2);
    }
}
