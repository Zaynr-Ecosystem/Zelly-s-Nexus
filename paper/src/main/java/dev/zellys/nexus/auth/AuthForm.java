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

import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogScreen;
import dev.zellys.nexus.dialog.PaperDialogs;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.bukkit.entity.Player;

final class AuthForm {
    private AuthForm() {
    }

    static void show(Translator translator, AuthService service, Player player) {
        boolean registered = service.hasAccount(player.getUniqueId());
        List<DialogInput> inputs = new ArrayList<>();
        inputs.add(password("password", translator, TranslationKey.DIALOG_AUTH_PASSWORD, service));
        if (!registered) {
            inputs.add(password("confirm", translator, TranslationKey.DIALOG_AUTH_CONFIRM, service));
        }
        PaperDialogs.Button submit = PaperDialogs.Button.beforeLogin(
                PaperDialogs.label(translator, registered ? TranslationKey.DIALOG_AUTH_LOGIN : TranslationKey.DIALOG_AUTH_REGISTER, DialogPalette.PASTEL_MINT),
                view -> {
                    String password = Objects.requireNonNullElse(view.getText("password"), "");
                    if (!registered && !password.equals(view.getText("confirm"))) {
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PASSWORD_MISMATCH));
                    } else {
                        player.performCommand("zn auth " + (registered ? "login " : "register ") + password);
                    }
                    if (!service.isAuthed(player.getUniqueId(), AuthModule.address(player))) {
                        show(translator, service, player);
                    }
                });
        DialogScreen screen = DialogScreen.create(translator, registered ? TranslationKey.DIALOG_AUTH_LOGIN_TITLE : TranslationKey.DIALOG_AUTH_REGISTER_TITLE)
                .header(registered ? TranslationKey.DIALOG_AUTH_LOGIN_BODY : TranslationKey.DIALOG_AUTH_REGISTER_BODY, player.getName())
                .columns(1)
                .canCloseWithEscape(false);
        for (DialogInput input : inputs) {
            screen.input(input);
        }
        screen.button(submit);
        screen.open(player);
    }

    private static DialogInput password(String key, Translator translator, TranslationKey label, AuthService service) {
        return DialogInput.text(key, PaperDialogs.label(translator, label, DialogPalette.SOFT_BLUE)).maxLength(service.security().maxPasswordLength()).build();
    }
}
