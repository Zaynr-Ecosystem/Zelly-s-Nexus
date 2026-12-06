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
import dev.zellys.nexus.auth.AuthService;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.text.Messages;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** The recovery code, admin reset, authenticator and PIN screens of the auth module. */
public final class RecoveryDialog {
    private RecoveryDialog() {}

    private static Component text(Translator t, TranslationKey key, TextColor color, Object... args) {
        return Component.text(t.get(key, args), color);
    }

    private static Component title(Translator t, TranslationKey key, TextColor color, Object... args) {
        return Component.text(t.get(key, args), color, TextDecoration.BOLD);
    }

    private static DialogButton back(ZellysNexus plugin, Runnable back) {
        return DialogNavigation.backButton(plugin, DialogOrigin.AUTH, p -> back.run());
    }

    private static DialogTextField field(Translator t, String key, TranslationKey label, int max, TranslationKey confirm) {
        return new DialogTextField(key, text(t, label, NexusDialogStyles.SOFT_BLUE), "", max, DialogTextField.DEFAULT_WIDTH,
                t.get(confirm)).asLocked();
    }

    /** One screen for the recovery code (saved or from an admin), the new password and its repeat. */
    public static void showRecover(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        AuthService service = AuthModule.service();
        if (bridge == null || service == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        int max = Math.max(32, service.security().maxPasswordLength());
        List<DialogFormField> fields = List.of(
            new DialogFormField.Text("code", text(t, TranslationKey.DIALOG_AUTH_RECOVER_CODE, NexusDialogStyles.SOFT_BLUE), "", 40),
            new DialogFormField.Text("new", text(t, TranslationKey.DIALOG_AUTH_RECOVER_NEW, NexusDialogStyles.SOFT_BLUE), "", max),
            new DialogFormField.Text("repeat", text(t, TranslationKey.DIALOG_AUTH_RECOVER_REPEAT, NexusDialogStyles.SOFT_BLUE), "", max));
        List<DialogBodyEntry> body = new ArrayList<>();
        for (String line : t.get(TranslationKey.DIALOG_AUTH_RECOVER_BODY).split("\n")) {
            body.add(DialogBodyEntry.text(Component.text(line, NexusDialogStyles.SOFT_GRAY)));
        }
        body = PrivacyWarning.add(t, body);
        bridge.showForm(player, title(t, TranslationKey.DIALOG_AUTH_RECOVER_TITLE, NexusDialogStyles.PASTEL_GOLD), body, fields,
            text(t, TranslationKey.DIALOG_AUTH_RECOVER_SUBMIT, NexusDialogStyles.PASTEL_MINT),
            values -> {
                String code = values.text("code").strip();
                String fresh = values.text("new").strip();
                if (code.isEmpty() || fresh.isEmpty()) {
                    showRecover(plugin, player, back);
                    return;
                }
                if (!fresh.equals(values.text("repeat").strip())) {
                    Messages.send(player, t, TranslationKey.AUTH_PASSWORD_MISMATCH);
                    showRecover(plugin, player, back);
                    return;
                }
                String ip = AuthModule.address(player);
                AuthModule.runAsyncAuth(plugin.getServer(), player,
                    () -> service.recoverWithCode(player.getUniqueId(), ip, code, fresh),
                    result -> {
                        report(t, service, player, result);
                        if (result == AuthService.AuthResult.OK || result == AuthService.AuthResult.LOCKED_OUT) {
                            back.run();
                        } else {
                            showRecover(plugin, player, back);
                        }
                    });
            },
            back(plugin, back));
    }

    private static void report(Translator t, AuthService service, Player player, AuthService.AuthResult result) {
        switch (result) {
            case OK -> Messages.send(player, t, TranslationKey.AUTH_RECOVERY_RESET_OK);
            case NOT_REGISTERED -> Messages.send(player, t, TranslationKey.AUTH_NOT_REGISTERED);
            case LOCKED_OUT -> Messages.send(player, t, TranslationKey.AUTH_TOO_MANY_ATTEMPTS,
                service.security().checkLock(player.getUniqueId(), AuthModule.address(player)).remainingSeconds());
            case SHORT_PASSWORD -> Messages.send(player, t, TranslationKey.AUTH_SHORT_PASSWORD, service.security().minPasswordLength());
            case LONG_PASSWORD -> Messages.send(player, t, TranslationKey.AUTH_LONG_PASSWORD, service.security().maxPasswordLength());
            case WEAK_PASSWORD -> Messages.send(player, t, TranslationKey.AUTH_WEAK_PASSWORD);
            default -> Messages.send(player, t, TranslationKey.AUTH_RECOVERY_INVALID);
        }
    }

    /** Asks the current password, then creates a recovery code and shows it once. */
    public static void showCreate(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        AuthService service = AuthModule.service();
        if (bridge == null || service == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        bridge.showValueInput(player, title(t, TranslationKey.DIALOG_AUTH_CREATE_TITLE, NexusDialogStyles.PASTEL_GOLD),
            PrivacyWarning.add(t, List.of(DialogBodyEntry.text(text(t, TranslationKey.DIALOG_AUTH_CREATE_BODY, NexusDialogStyles.SOFT_GRAY)))),
            field(t, "password", TranslationKey.DIALOG_AUTH_CURRENT_PW, Math.max(32, service.security().maxPasswordLength()),
                TranslationKey.DIALOG_AUTH_CREATE_SHORT),
            raw -> {
                String password = raw == null ? "" : raw.strip();
                if (password.isEmpty()) {
                    back.run();
                    return;
                }
                String ip = AuthModule.address(player);
                AuthModule.runAsyncAuth(plugin.getServer(), player,
                    () -> service.issueRecoveryCode(player.getUniqueId(), ip, password),
                    outcome -> {
                        if (outcome.result() == AuthService.AuthResult.OK) {
                            showCode(plugin, player, outcome.code(), TranslationKey.DIALOG_AUTH_CODE_TITLE, back);
                        } else {
                            passwordError(t, service, player, outcome.result());
                            back.run();
                        }
                    });
            },
            back(plugin, back));
    }

    private static void passwordError(Translator t, AuthService service, Player player, AuthService.AuthResult result) {
        if (result == AuthService.AuthResult.LOCKED_OUT) {
            Messages.send(player, t, TranslationKey.AUTH_TOO_MANY_ATTEMPTS,
                service.security().checkLock(player.getUniqueId(), AuthModule.address(player)).remainingSeconds());
        } else {
            Messages.send(player, t, TranslationKey.AUTH_WRONG_PASSWORD);
        }
    }

    /** Shows a code once, with a copy button and the "save it" warning. */
    public static void showCode(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull String code,
                                @NotNull TranslationKey titleKey, @NotNull Runnable done) {
        showSecret(plugin, player, code, titleKey, List.of(TranslationKey.DIALOG_AUTH_CODE_BODY, TranslationKey.DIALOG_AUTH_CODE_EFFECT),
            TranslationKey.DIALOG_AUTH_CODE_COPY, TranslationKey.DIALOG_AUTH_CODE_SAVED, done, List.of());
    }

    private static void showSecret(ZellysNexus plugin, Player player, String secret, TranslationKey titleKey,
                                   List<TranslationKey> lines, TranslationKey copyLabel, TranslationKey doneLabel,
                                   Runnable done, List<Object> titleArgs) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        List<Component> body = new ArrayList<>();
        body.add(Component.text(secret, NexusDialogStyles.PASTEL_MINT, TextDecoration.BOLD));
        for (TranslationKey line : lines) {
            body.add(text(t, line, NexusDialogStyles.SOFT_GRAY));
        }
        DialogButton copy = DialogButton.copy("copy", text(t, copyLabel, NexusDialogStyles.PASTEL_GOLD),
            text(t, TranslationKey.DIALOG_AUTH_CODE_COPY_TIP, NexusDialogStyles.DARK_GRAY), secret,
            p -> Messages.send(p, t, TranslationKey.AUTH_RECOVERY_GENERATED, secret));
        DialogButton ok = new DialogButton("saved", text(t, doneLabel, NexusDialogStyles.PASTEL_MINT),
            text(t, TranslationKey.DIALOG_RETURN_PREVIOUS, NexusDialogStyles.DARK_GRAY), p -> done.run());
        bridge.showConfirmation(player, title(t, titleKey, NexusDialogStyles.PASTEL_GOLD, titleArgs.toArray()), body, copy, ok);
    }

    /** Delete my account: the password first, then a confirmation in danger colour; same effect as /zn auth unregister. */
    public static void showDelete(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        AuthService service = AuthModule.service();
        if (bridge == null || service == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        bridge.showValueInput(player, title(t, TranslationKey.DIALOG_AUTH_DELETE_BTN, NexusDialogStyles.PASTEL_CORAL),
            List.of(DialogBodyEntry.text(text(t, TranslationKey.DIALOG_AUTH_DELETE_BODY, NexusDialogStyles.SOFT_GRAY))),
            field(t, "password", TranslationKey.DIALOG_AUTH_CURRENT_PW, Math.max(32, service.security().maxPasswordLength()),
                TranslationKey.DIALOG_NEXT),
            raw -> {
                String password = raw == null ? "" : raw.strip();
                if (password.isEmpty()) {
                    back.run();
                    return;
                }
                DialogButton yes = new DialogButton("delete_yes", text(t, TranslationKey.DIALOG_AUTH_DELETE_YES, NexusDialogStyles.PASTEL_CORAL),
                    text(t, TranslationKey.DIALOG_AUTH_DELETE_TIP, NexusDialogStyles.DARK_GRAY),
                    DialogActionGuard.onceClick("auth:delete", p -> {
                        bridge.closeDialog(p);
                        dev.zellys.nexus.auth.AuthSubcommand command = AuthModule.command();
                        if (command != null) {
                            command.unregister(p, password);
                        }
                    }));
                bridge.showConfirmation(player, title(t, TranslationKey.DIALOG_AUTH_DELETE_CONFIRM, NexusDialogStyles.PASTEL_CORAL),
                    List.of(text(t, TranslationKey.DIALOG_AUTH_DELETE_BODY, NexusDialogStyles.SOFT_GRAY)), yes, back(plugin, back));
            },
            back(plugin, back));
    }

    /** Offers a recovery code right after registering; "Later" asks nothing more. */
    public static void showOffer(@NotNull ZellysNexus plugin, @NotNull Player player) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        AuthService service = AuthModule.service();
        if (bridge == null || service == null || !service.recoveryOfferDue(player.getUniqueId())) {
            return;
        }
        Translator t = plugin.translator();
        DialogButton create = new DialogButton("offer_create", text(t, TranslationKey.DIALOG_AUTH_CREATE_SUBMIT, NexusDialogStyles.PASTEL_MINT),
            text(t, TranslationKey.DIALOG_AUTH_RECOVERY_TIP, NexusDialogStyles.DARK_GRAY),
            p -> showCreate(plugin, p, () -> bridge.closeDialog(p)));
        DialogButton later = new DialogButton("offer_later", text(t, TranslationKey.DIALOG_AUTH_OFFER_LATER, NexusDialogStyles.SOFT_GRAY),
            text(t, TranslationKey.DIALOG_AUTH_RECOVERY_TIP, NexusDialogStyles.DARK_GRAY),
            p -> {
                service.dismissRecoveryOffer(p.getUniqueId());
                bridge.closeDialog(p);
            });
        bridge.showConfirmation(player, title(t, TranslationKey.DIALOG_AUTH_OFFER_TITLE, NexusDialogStyles.PASTEL_GOLD),
            List.of(text(t, TranslationKey.DIALOG_AUTH_OFFER_BODY, NexusDialogStyles.SOFT_GRAY)), create, later);
    }

    /** The admin sees the reset code once; the player must receive it from the admin. */
    public static void showResetCode(@NotNull ZellysNexus plugin, @NotNull Player admin, @NotNull String target,
                                     @NotNull String code, long minutes) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, admin);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, admin);
            return;
        }
        Translator t = plugin.translator();
        List<Component> body = List.of(
            Component.text(code, NexusDialogStyles.PASTEL_MINT, TextDecoration.BOLD),
            text(t, TranslationKey.DIALOG_AUTH_RESET_CODE_BODY, NexusDialogStyles.SOFT_GRAY, minutes));
        DialogButton copy = DialogButton.copy("copy", text(t, TranslationKey.DIALOG_AUTH_CODE_COPY, NexusDialogStyles.PASTEL_GOLD),
            text(t, TranslationKey.DIALOG_AUTH_CODE_COPY_TIP, NexusDialogStyles.DARK_GRAY), code,
            p -> Messages.send(p, t, TranslationKey.AUTH_RESET_ISSUED, target, minutes, code));
        DialogButton done = new DialogButton("done", text(t, TranslationKey.DIALOG_AUTH_RESET_DONE, NexusDialogStyles.PASTEL_MINT),
            text(t, TranslationKey.DIALOG_RETURN_PREVIOUS, NexusDialogStyles.DARK_GRAY), p -> bridge.closeDialog(p));
        bridge.showConfirmation(admin, title(t, TranslationKey.DIALOG_AUTH_RESET_CODE_TITLE, NexusDialogStyles.PASTEL_GOLD, target),
            body, copy, done);
    }

    /** Player name and admin access code; {@code cancel} cancels a pending reset instead of issuing one. */
    public static void showResetForm(@NotNull ZellysNexus plugin, @NotNull Player admin, boolean cancel, @NotNull Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, admin);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, admin);
            return;
        }
        Translator t = plugin.translator();
        TranslationKey btn = cancel ? TranslationKey.DIALOG_AUTH_RESETCANCEL_BTN : TranslationKey.DIALOG_AUTH_RESET_BTN;
        List<DialogFormField> fields = List.of(
            new DialogFormField.Text("player", text(t, TranslationKey.DIALOG_AUTH_RESET_PLAYER, NexusDialogStyles.SOFT_BLUE), "", 16),
            new DialogFormField.Text("code", text(t, TranslationKey.DIALOG_AUTH_RESET_ACCESS, NexusDialogStyles.SOFT_BLUE), "", 64));
        bridge.showForm(admin, title(t, btn, NexusDialogStyles.PASTEL_GOLD),
            List.of(DialogBodyEntry.text(text(t, TranslationKey.DIALOG_AUTH_RESET_BODY, NexusDialogStyles.SOFT_GRAY))), fields,
            text(t, cancel ? TranslationKey.DIALOG_AUTH_RESETCANCEL_BTN : TranslationKey.DIALOG_AUTH_RESET_REVIEW, NexusDialogStyles.PASTEL_MINT),
            values -> {
                String name = values.text("player").strip();
                String code = values.text("code").strip();
                if (name.isEmpty() || code.isEmpty()) {
                    back.run();
                    return;
                }
                if (cancel) {
                    runAdmin(admin, "resetcancel", name, code);
                    back.run();
                    return;
                }
                showResetReview(plugin, admin, name, code, back);
            },
            back(plugin, back));
    }

    private static void runAdmin(Player admin, String sub, String name, String code) {
        dev.zellys.nexus.auth.AuthSubcommand command = AuthModule.command();
        if (command != null) {
            command.adminRecovery(admin, new String[] {"admin", sub, name, code});
        }
    }

    private static void showResetReview(ZellysNexus plugin, Player admin, String name, String code, Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, admin);
        AuthService service = AuthModule.service();
        if (bridge == null || service == null) {
            return;
        }
        Translator t = plugin.translator();
        DialogButton create = new DialogButton("reset_create", text(t, TranslationKey.DIALOG_AUTH_RESET_CREATE, NexusDialogStyles.PASTEL_CORAL),
            text(t, TranslationKey.DIALOG_AUTH_RESET_TIP, NexusDialogStyles.DARK_GRAY),
            DialogActionGuard.onceClick("auth:reset-create", p -> runAdmin(admin, "reset", name, code)));
        bridge.showConfirmation(admin, title(t, TranslationKey.DIALOG_AUTH_RESET_CONFIRM_TITLE, NexusDialogStyles.PASTEL_GOLD, name),
            List.of(text(t, TranslationKey.DIALOG_AUTH_RESET_CONFIRM_BODY, NexusDialogStyles.SOFT_GRAY, service.adminCodeMinutes())),
            create, back(plugin, back));
    }

    /** Who has a recovery code and when one was used; never a code value. */
    public static void showOverview(@NotNull ZellysNexus plugin, @NotNull Player admin, @NotNull Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, admin);
        AuthService service = AuthModule.service();
        if (bridge == null || service == null) {
            DialogUnavailable.notify(plugin, admin);
            return;
        }
        Translator t = plugin.translator();
        List<AuthService.RecoveryRow> rows = service.recoveryOverview();
        List<Component> body = new ArrayList<>();
        if (rows.isEmpty()) {
            body.add(text(t, TranslationKey.AUTH_OVERVIEW_EMPTY, NexusDialogStyles.SOFT_GRAY));
        } else {
            body.add(text(t, TranslationKey.AUTH_OVERVIEW_HEADER, NexusDialogStyles.PASTEL_GOLD, rows.size()));
            for (AuthService.RecoveryRow row : rows.subList(0, Math.min(rows.size(), 12))) {
                String name = plugin.getServer().getOfflinePlayer(row.uuid()).getName();
                body.add(text(t, TranslationKey.AUTH_OVERVIEW_ROW, NexusDialogStyles.SOFT_GRAY,
                    name != null ? name : row.uuid().toString(),
                    t.get(row.active() ? TranslationKey.STATE_ENABLED : TranslationKey.STATE_NONE),
                    stamp(t, row.createdAt()), stamp(t, row.usedAt()),
                    t.get(row.pendingReset() ? TranslationKey.STATE_ENABLED : TranslationKey.STATE_NONE)));
            }
        }
        DialogButton ok = new DialogButton("overview_back", text(t, TranslationKey.DIALOG_BACK, NexusDialogStyles.PASTEL_MINT),
            text(t, TranslationKey.DIALOG_RETURN_PREVIOUS, NexusDialogStyles.DARK_GRAY), p -> back.run());
        bridge.showNotice(admin, title(t, TranslationKey.DIALOG_AUTH_OVERVIEW_BTN, NexusDialogStyles.PASTEL_GOLD), body, ok);
    }

    public static String stamp(Translator t, long epochSeconds) {
        return epochSeconds <= 0 ? t.get(TranslationKey.AUTH_RECOVERY_NEVER) : AuthService.formatTime(epochSeconds);
    }

    /** The authenticator key in a dialog, then the 6-digit code that turns it on. */
    public static void showTotpKey(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull AuthService service,
                                   @NotNull String secret, @NotNull Runnable back) {
        Translator t = plugin.translator();
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        List<Component> body = List.of(
            Component.text(secret, NexusDialogStyles.PASTEL_MINT, TextDecoration.BOLD),
            text(t, TranslationKey.DIALOG_AUTH_TOTP_BODY, NexusDialogStyles.SOFT_GRAY));
        DialogButton copy = DialogButton.copy("copy", text(t, TranslationKey.DIALOG_AUTH_TOTP_COPY, NexusDialogStyles.PASTEL_GOLD),
            text(t, TranslationKey.DIALOG_AUTH_CODE_COPY_TIP, NexusDialogStyles.DARK_GRAY), secret,
            p -> Messages.send(p, t, TranslationKey.AUTH_TOTP_SETUP, secret));
        DialogButton next = new DialogButton("totp_next", text(t, TranslationKey.DIALOG_AUTH_TOTP_NEXT, NexusDialogStyles.PASTEL_MINT),
            text(t, TranslationKey.DIALOG_AUTH_TOTP_BODY, NexusDialogStyles.DARK_GRAY),
            p -> bridge.showValueInput(p, title(t, TranslationKey.DIALOG_AUTH_TOTP_TITLE, NexusDialogStyles.PASTEL_MINT),
                List.of(DialogBodyEntry.text(text(t, TranslationKey.DIALOG_AUTH_TOTP_BODY, NexusDialogStyles.SOFT_GRAY))),
                field(t, "code", TranslationKey.DIALOG_AUTH_TOTP_CODE, 16, TranslationKey.DIALOG_SAVE),
                raw -> {
                    String code = raw == null ? "" : raw.strip();
                    if (!code.isEmpty()) {
                        Messages.send(p, t, service.confirmTotp(p.getUniqueId(), code)
                            ? TranslationKey.AUTH_TOTP_ENABLED : TranslationKey.AUTH_TOTP_INVALID);
                    }
                    back.run();
                },
                back(plugin, back)));
        bridge.showConfirmation(player, title(t, TranslationKey.DIALOG_AUTH_TOTP_TITLE, NexusDialogStyles.PASTEL_MINT), body, copy, next);
    }

    /** Password step for the security changes that remove a second step (authenticator or PIN). */
    public static void showPasswordStep(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull TranslationKey titleKey,
                                        boolean totp, @NotNull Runnable back) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        AuthService service = AuthModule.service();
        if (bridge == null || service == null) {
            DialogUnavailable.notify(plugin, player);
            return;
        }
        Translator t = plugin.translator();
        bridge.showValueInput(player, title(t, titleKey, NexusDialogStyles.PASTEL_GOLD),
            PrivacyWarning.add(t, List.of(DialogBodyEntry.text(text(t, TranslationKey.DIALOG_AUTH_CREATE_BODY, NexusDialogStyles.SOFT_GRAY)))),
            field(t, "password", TranslationKey.DIALOG_AUTH_CURRENT_PW, Math.max(32, service.security().maxPasswordLength()),
                TranslationKey.DIALOG_SAVE),
            raw -> {
                String password = raw == null ? "" : raw.strip();
                if (password.isEmpty()) {
                    back.run();
                    return;
                }
                String ip = AuthModule.address(player);
                AuthModule.runAsyncAuth(plugin.getServer(), player,
                    () -> totp ? service.disableTotp(player.getUniqueId(), ip, password) : service.resetPin(player.getUniqueId(), ip, password),
                    result -> {
                        if (result == AuthService.AuthResult.OK) {
                            Messages.send(player, t, totp ? TranslationKey.AUTH_TOTP_DISABLED : TranslationKey.AUTH_PIN_RESET);
                        } else {
                            passwordError(t, service, player, result);
                        }
                        back.run();
                    });
            },
            back(plugin, back));
    }
}
