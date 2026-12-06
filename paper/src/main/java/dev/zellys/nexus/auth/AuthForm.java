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

public final class AuthForm {
    private AuthForm() {
    }

    public static void show(Translator translator, AuthService service, Player player) {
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
                : TranslationKey.DIALOG_AUTH_REGISTER_BODY, player.getName(), service.security().minPasswordLength()), TextColor.color(DialogPalette.TEXT_WHITE));
        List<Component> lines = new ArrayList<>(List.of(body));
        if (registered) {
            lines.add(Component.text(translator.get(TranslationKey.AUTH_RECOVER_HINT), TextColor.color(DialogPalette.SOFT_GRAY)));
        }
        Component privacy = dev.zellys.nexus.dialog.PrivacyWarning.line(translator);
        if (privacy != null) {
            lines.add(privacy);
        }
        return forms.showAuth(player, title, lines, fields(translator, service, registered, totp, pin),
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
                .header(registered ? TranslationKey.DIALOG_AUTH_LOGIN_BODY : TranslationKey.DIALOG_AUTH_REGISTER_BODY, player.getName(), service.security().minPasswordLength())
                .columns(1)
                .canCloseWithEscape(false);
        Component privacy = dev.zellys.nexus.dialog.PrivacyWarning.line(translator);
        if (privacy != null) {
            screen.header(privacy);
        }
        for (DialogInput input : inputs) {
            screen.input(input);
        }
        screen.button(submit);
        if (registered) {
            screen.button(PaperDialogs.Button.beforeLogin(
                    PaperDialogs.label(translator, TranslationKey.DIALOG_AUTH_CANNOT_SIGNIN_BTN, DialogPalette.PASTEL_GOLD),
                    view -> recover(translator, service, player)));
        }
        screen.open(player);
    }

    /** The single recovery screen: code, new password and its repeat. */
    public static void recover(Translator translator, AuthService service, Player player) {
        try {
            ZellysNexus plugin = JavaPlugin.getPlugin(ZellysNexus.class);
            dev.zellys.nexus.dialog.RecoveryDialog.showRecover(plugin, player, () -> show(translator, service, player));
        } catch (RuntimeException error) {
            Messages.send(player, translator, TranslationKey.AUTH_RECOVER_USAGE);
        }
    }

    private static void submit(Translator translator, AuthService service, Player player,
                               boolean registered, boolean totp, boolean pin, List<String> values) {
        String password = value(values, 0);
        if (!registered) {
            if (!password.equals(value(values, 1))) {
                Messages.send(player, translator, TranslationKey.AUTH_PASSWORD_MISMATCH);
                show(translator, service, player);
                return;
            }
            String addr = AuthModule.address(player);
            String name = player.getName();
            AuthModule.runAsyncAuth(player.getServer(), player,
                    () -> service.register(player.getUniqueId(), addr, password, name),
                    result -> {
                        report(translator, service, player, result, true);
                        if (!service.isAuthed(player.getUniqueId(), addr)) {
                            show(translator, service, player);
                        }
                    });
        } else {
            int index = 1;
            String code = totp ? value(values, index++) : null;
            String pinValue = pin ? value(values, index) : null;
            String addr = AuthModule.address(player);
            AuthModule.runAsyncAuth(player.getServer(), player,
                    () -> service.login(player.getUniqueId(), addr, password, code, pinValue),
                    result -> {
                        report(translator, service, player, result, false);
                        if (!service.isAuthed(player.getUniqueId(), addr)) {
                            show(translator, service, player);
                        }
                    });
        }
    }

    private static void report(Translator translator, AuthService service, Player player,
                               AuthService.AuthResult result, boolean register) {
        switch (result) {
            case OK -> {
                Messages.send(player, translator,
                        register ? TranslationKey.AUTH_REGISTERED : TranslationKey.AUTH_LOGGED_IN);
                AuthModule.onLoginSuccess(null, player);
            }
            case ALREADY_REGISTERED -> Messages.send(player, translator, TranslationKey.AUTH_ALREADY_REGISTERED);
            case NOT_REGISTERED -> Messages.send(player, translator, TranslationKey.AUTH_NOT_REGISTERED);
            case TOO_MANY_ACCOUNTS -> Messages.send(player, translator, TranslationKey.AUTH_TOO_MANY_ACCOUNTS);
            case SHORT_PASSWORD -> Messages.send(player, translator, TranslationKey.AUTH_SHORT_PASSWORD, service.security().minPasswordLength());
            case LONG_PASSWORD -> Messages.send(player, translator, TranslationKey.AUTH_LONG_PASSWORD, service.security().maxPasswordLength());
            case WEAK_PASSWORD -> Messages.send(player, translator, TranslationKey.AUTH_WEAK_PASSWORD);
            case LOCKED_OUT -> {
                AuthSecurity.LockStatus lock = service.security().checkLock(player.getUniqueId(), AuthModule.address(player));
                Messages.send(player, translator, TranslationKey.AUTH_TOO_MANY_ATTEMPTS, lock.remainingSeconds());
            }
            case TOTP_REQUIRED -> Messages.send(player, translator, TranslationKey.AUTH_TOTP_REQUIRED);
            case TOTP_INVALID -> Messages.send(player, translator, TranslationKey.AUTH_TOTP_INVALID);
            case PIN_REQUIRED -> Messages.send(player, translator, TranslationKey.AUTH_PIN_REQUIRED);
            case PIN_INVALID, PIN_FORMAT -> Messages.send(player, translator, TranslationKey.AUTH_PIN_INVALID);
            case WRONG_PASSWORD -> Messages.send(player, translator, TranslationKey.AUTH_WRONG_PASSWORD);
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
