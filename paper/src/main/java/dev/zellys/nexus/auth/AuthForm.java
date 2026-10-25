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

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.dialog.DialogPalette;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.AuthFormBridge;
import dev.zellys.nexus.dialog.DialogBridge;
import dev.zellys.nexus.dialog.DialogBridgeFactory;
import dev.zellys.nexus.dialog.DialogScreen;
import dev.zellys.nexus.dialog.DialogTextField;
import dev.zellys.nexus.dialog.PaperDialogs;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

final class AuthForm {
    private AuthForm() {
    }

    static void show(Translator translator, AuthService service, Player player) {
        boolean registered = service.hasAccount(player.getUniqueId());
        boolean totp = registered && service.requiresTotp(player.getUniqueId());
        boolean pin = registered && service.requiresPin(player.getUniqueId());
        if (showBedrock(translator, service, player, registered, totp, pin)) {
            return;
        }
        showPaper(translator, service, player, registered, totp, pin);
    }

    private static boolean showBedrock(Translator translator, AuthService service, Player player,
                                       boolean registered, boolean totp, boolean pin) {
        ZellysNexus plugin;
        try {
            plugin = JavaPlugin.getPlugin(ZellysNexus.class);
        } catch (RuntimeException error) {
            return false;
        }
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (!(bridge instanceof AuthFormBridge forms)) {
            return false;
        }
        Component title = Component.text(translator.get(registered
                ? TranslationKey.DIALOG_AUTH_LOGIN_TITLE
                : TranslationKey.DIALOG_AUTH_REGISTER_TITLE), TextColor.color(DialogPalette.PASTEL_BLUE));
        Component body = Component.text(translator.get(registered
                ? TranslationKey.DIALOG_AUTH_LOGIN_BODY
                : TranslationKey.DIALOG_AUTH_REGISTER_BODY, player.getName()), TextColor.color(DialogPalette.TEXT_WHITE));
        return forms.showAuth(player, title, List.of(body), fields(translator, service, registered, totp, pin),
                values -> submit(translator, service, player, registered, totp, pin, values));
    }

    private static void showPaper(Translator translator, AuthService service, Player player,
                                  boolean registered, boolean totp, boolean pin) {
        List<DialogInput> inputs = new ArrayList<>();
        inputs.add(password("password", translator, TranslationKey.DIALOG_AUTH_PASSWORD, service));
        if (!registered) {
            inputs.add(password("confirm", translator, TranslationKey.DIALOG_AUTH_CONFIRM, service));
        }
        if (totp) {
            inputs.add(DialogInput.text("totp", PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_TOTP_INPUT, DialogPalette.SOFT_BLUE)).maxLength(16).build());
        }
        if (pin) {
            inputs.add(DialogInput.text("pin", PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_PIN_INPUT, DialogPalette.SOFT_BLUE)).maxLength(16).build());
        }
        PaperDialogs.Button submit = PaperDialogs.Button.beforeLogin(
                PaperDialogs.label(translator, registered ? TranslationKey.DIALOG_AUTH_LOGIN : TranslationKey.DIALOG_AUTH_REGISTER, DialogPalette.PASTEL_MINT),
                view -> {
                    List<String> values = new ArrayList<>();
                    values.add(Objects.requireNonNullElse(view.getText("password"), ""));
                    if (!registered) {
                        values.add(Objects.requireNonNullElse(view.getText("confirm"), ""));
                    }
                    if (totp) {
                        values.add(Objects.requireNonNullElse(view.getText("totp"), "").strip());
                    }
                    if (pin) {
                        values.add(Objects.requireNonNullElse(view.getText("pin"), "").strip());
                    }
                    submit(translator, service, player, registered, totp, pin, values);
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

    private static void submit(Translator translator, AuthService service, Player player,
                               boolean registered, boolean totp, boolean pin, List<String> values) {
        String password = value(values, 0);
        if (!registered) {
            if (!password.equals(value(values, 1))) {
                player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PASSWORD_MISMATCH));
            } else {
                report(translator, service, player, service.register(player.getUniqueId(),
                        AuthModule.address(player), password, player.getName()), true);
            }
        } else {
            int index = 1;
            String code = totp ? value(values, index++) : null;
            String pinValue = pin ? value(values, index) : null;
            report(translator, service, player, service.login(player.getUniqueId(),
                    AuthModule.address(player), password, code, pinValue), false);
        }
        if (!service.isAuthed(player.getUniqueId(), AuthModule.address(player))) {
            show(translator, service, player);
        }
    }

    private static void report(Translator translator, AuthService service, Player player,
                               AuthService.AuthResult result, boolean register) {
        switch (result) {
            case OK -> {
                player.sendMessage(Messages.of(translator,
                        register ? TranslationKey.AUTH_REGISTERED : TranslationKey.AUTH_LOGGED_IN));
                if (AuthModule.worldManager() != null) {
                    AuthModule.worldManager().teleportBack(player);
                }
                dev.zellys.nexus.integration.HollowKraftBridge.sendPayload(player, "auth_status", "{\"authenticated\":true}");
            }
            case ALREADY_REGISTERED -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_ALREADY_REGISTERED));
            case NOT_REGISTERED -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_NOT_REGISTERED));
            case TOO_MANY_ACCOUNTS -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_TOO_MANY_ACCOUNTS));
            case SHORT_PASSWORD -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_SHORT_PASSWORD));
            case LONG_PASSWORD -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_LONG_PASSWORD, service.security().maxPasswordLength()));
            case WEAK_PASSWORD -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_WEAK_PASSWORD));
            case LOCKED_OUT -> {
                AuthSecurity.LockStatus lock = service.security().checkLock(player.getUniqueId(), AuthModule.address(player));
                player.sendMessage(Messages.of(translator, TranslationKey.AUTH_TOO_MANY_ATTEMPTS, lock.remainingSeconds()));
            }
            case TOTP_REQUIRED -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_TOTP_REQUIRED));
            case TOTP_INVALID -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_TOTP_INVALID));
            case PIN_REQUIRED -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PIN_REQUIRED));
            case PIN_INVALID -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PIN_INVALID));
            case WRONG_PASSWORD -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_WRONG_PASSWORD));
        }
    }

    private static List<DialogTextField> fields(Translator translator, AuthService service,
                                                boolean registered, boolean totp, boolean pin) {
        List<DialogTextField> fields = new ArrayList<>();
        fields.add(new DialogTextField("password",
                PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_PASSWORD, DialogPalette.SOFT_BLUE),
                "", service.security().maxPasswordLength(), DialogTextField.DEFAULT_WIDTH, DialogTextField.DEFAULT_CONFIRM));
        if (!registered) {
            fields.add(new DialogTextField("confirm",
                    PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_CONFIRM, DialogPalette.SOFT_BLUE),
                    "", service.security().maxPasswordLength(), DialogTextField.DEFAULT_WIDTH, DialogTextField.DEFAULT_CONFIRM));
        }
        if (totp) {
            fields.add(new DialogTextField("totp",
                    PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_TOTP_INPUT, DialogPalette.SOFT_BLUE),
                    "", 16, DialogTextField.DEFAULT_WIDTH, DialogTextField.DEFAULT_CONFIRM));
        }
        if (pin) {
            fields.add(new DialogTextField("pin",
                    PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_PIN_INPUT, DialogPalette.SOFT_BLUE),
                    "", 16, DialogTextField.DEFAULT_WIDTH, DialogTextField.DEFAULT_CONFIRM));
        }
        return fields;
    }

    private static DialogInput password(String key, Translator translator, TranslationKey label, AuthService service) {
        return DialogInput.text(key, PaperDialogs.label(translator, label, DialogPalette.SOFT_BLUE)).maxLength(service.security().maxPasswordLength()).build();
    }

    private static String value(List<String> values, int index) {
        return index >= 0 && index < values.size() ? values.get(index) : "";
    }
}
