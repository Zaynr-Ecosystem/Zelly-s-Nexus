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
import dev.zellys.nexus.antibot.AntibotModule;
import dev.zellys.nexus.antibot.AntibotService;
import dev.zellys.nexus.auth.AuthForm;
import dev.zellys.nexus.auth.AuthModule;
import dev.zellys.nexus.auth.AuthService;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.text.Messages;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class AuthDialog {
    private AuthDialog() {}

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player, @NotNull DialogOrigin backOrigin) {
        show(plugin, player, backOrigin, null);
    }

    public static void show(@NotNull ZellysNexus plugin, @NotNull Player player,
                            @NotNull DialogOrigin backOrigin, @Nullable Runnable customBack) {
        DialogBridge bridge = DialogBridgeFactory.getBridge(plugin, player);
        if (bridge == null) {
            dev.zellys.nexus.dialog.DialogUnavailable.notify(plugin, player);
            return;
        }

        Translator t = plugin.translator();
        AuthService service = AuthModule.service();
        boolean authed = service != null && service.isAuthed(player.getUniqueId(), AuthModule.address(player));
        Runnable reopen = () -> show(plugin, player, backOrigin, customBack);
        DialogButton exit = buildExitButton(plugin, bridge, backOrigin, customBack);

        Component title = Component.text(
            t.get(TranslationKey.DIALOG_AUTH_MENU_TITLE),
            NexusDialogStyles.PASTEL_PURPLE,
            TextDecoration.BOLD
        );

        if (!authed) {
            List<DialogBodyEntry> body = List.of(
                DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_AUTH_UNAUTHED_BODY), NexusDialogStyles.SOFT_GRAY))
            );
            List<DialogButton> actions = new ArrayList<>();
            actions.add(new DialogButton(
                "auth_form",
                Component.text(t.get(TranslationKey.DIALOG_AUTH_OPEN_FORM_BTN), NexusDialogStyles.PASTEL_MINT),
                Component.text(t.get(TranslationKey.DIALOG_CLICK_TO_OPEN), NexusDialogStyles.DARK_GRAY),
                p -> {
                    if (service != null) {
                        AuthForm.show(t, service, p);
                    } else {
                        bridge.closeDialog(p);
                    }
                }
            ));
            if (service != null && service.hasAccount(player.getUniqueId())) {
                actions.add(new DialogButton(
                    "recover_code",
                    Component.text(t.get(TranslationKey.DIALOG_AUTH_CANNOT_SIGNIN_BTN), NexusDialogStyles.PASTEL_GOLD),
                    Component.text(t.get(TranslationKey.DIALOG_AUTH_CANNOT_SIGNIN_TIP), NexusDialogStyles.DARK_GRAY),
                    p -> RecoveryDialog.showRecover(plugin, p, reopen)
                ));
            }
            bridge.showMultiAction(player, title, body, actions, exit, 2);
            return;
        }

        String mode = Objects.requireNonNullElse(service.accountMode(player.getUniqueId()), t.get(TranslationKey.STATE_NONE));
        boolean pwConfigured = service.hasConfiguredPassword(player.getUniqueId());
        String pwStatus = t.get(pwConfigured ? TranslationKey.DIALOG_AUTH_PW_CONFIGURED : TranslationKey.DIALOG_AUTH_PW_AUTO);
        AuthService.RecoveryStatus recovery = service.recoveryStatus(player.getUniqueId());
        boolean hasRecovery = recovery.active();
        String recoveryStatus = hasRecovery
            ? t.get(TranslationKey.DIALOG_AUTH_STATUS_ACTIVE, RecoveryDialog.stamp(t, recovery.createdAt()))
            : t.get(TranslationKey.STATE_NONE);
        boolean remembered = service.isRemembered(player.getUniqueId());

        List<DialogBodyEntry> body = new ArrayList<>(List.of(
            DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_AUTH_STATUS_BODY, player.getName()), NexusDialogStyles.SOFT_BLUE)),
            DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_AUTH_SUMMARY_MODE, mode), NexusDialogStyles.SOFT_GRAY)),
            DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_AUTH_SUMMARY_PW, pwStatus),
                pwConfigured ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.PASTEL_GOLD)),
            DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_AUTH_SUMMARY_RECOVERY, recoveryStatus),
                hasRecovery ? NexusDialogStyles.PASTEL_MINT : NexusDialogStyles.SOFT_GRAY))
        ));
        if (recovery.usedAt() > 0) {
            body.add(DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_AUTH_STATUS_USED,
                RecoveryDialog.stamp(t, recovery.usedAt())), NexusDialogStyles.SOFT_GRAY)));
        }

        List<DialogButton> actions = new ArrayList<>();

        if (!pwConfigured) {
            actions.add(new DialogButton(
                "setpassword",
                Component.text(t.get(TranslationKey.DIALOG_AUTH_SET_PW_BTN), NexusDialogStyles.PASTEL_GOLD),
                Component.text(t.get(TranslationKey.DIALOG_AUTH_SET_PW_TIP), NexusDialogStyles.DARK_GRAY),
                p -> showSetPassword(plugin, bridge, service, p, reopen)
            ));
        } else {
            actions.add(new DialogButton(
                "changepassword",
                Component.text(t.get(TranslationKey.DIALOG_AUTH_CHANGE_PW_BTN), NexusDialogStyles.PASTEL_PURPLE),
                Component.text(t.get(TranslationKey.DIALOG_AUTH_CHANGE_PW_TIP), NexusDialogStyles.DARK_GRAY),
                p -> showChangePasswordOld(plugin, bridge, service, p, reopen)
            ));
        }

        actions.add(new DialogButton(
            "recovery",
            Component.text(t.get(TranslationKey.DIALOG_AUTH_RECOVERY_BTN), NexusDialogStyles.PASTEL_GOLD),
            Component.text(t.get(TranslationKey.DIALOG_AUTH_RECOVERY_TIP), NexusDialogStyles.DARK_GRAY),
            p -> RecoveryDialog.showCreate(plugin, p, reopen)
        ));

        actions.add(new DialogButton(
            "pin",
            Component.text(t.get(TranslationKey.DIALOG_AUTH_PIN_BTN), NexusDialogStyles.SOFT_BLUE),
            Component.text(t.get(TranslationKey.DIALOG_AUTH_PIN_TIP), NexusDialogStyles.DARK_GRAY),
            p -> showSetPin(plugin, bridge, service, p, reopen)
        ));

        if (service.requiresPin(player.getUniqueId())) {
            actions.add(new DialogButton(
                "pin_remove",
                Component.text(t.get(TranslationKey.DIALOG_AUTH_PIN_REMOVE_BTN), NexusDialogStyles.SOFT_BLUE),
                Component.text(t.get(TranslationKey.DIALOG_AUTH_PIN_REMOVE_TIP), NexusDialogStyles.DARK_GRAY),
                p -> RecoveryDialog.showPasswordStep(plugin, p, TranslationKey.DIALOG_AUTH_PIN_REMOVE_BTN, false, reopen)
            ));
        }

        actions.add(new DialogButton(
            "totp",
            Component.text(t.get(TranslationKey.DIALOG_AUTH_TOTP_BTN), NexusDialogStyles.PASTEL_MINT),
            Component.text(t.get(TranslationKey.DIALOG_AUTH_TOTP_TIP), NexusDialogStyles.DARK_GRAY),
            p -> {
                if (service.requiresTotp(p.getUniqueId())) {
                    RecoveryDialog.showPasswordStep(plugin, p, TranslationKey.DIALOG_AUTH_TOTP_OFF_TITLE, true, reopen);
                } else {
                    RecoveryDialog.showTotpKey(plugin, p, service, service.setupTotp(p.getUniqueId()), reopen);
                }
            }
        ));

        actions.add(new DialogButton(
            "remember",
            NexusDialogStyles.toggleButtonLabel(
                t.get(remembered ? TranslationKey.AUTH_REMEMBER_ON : TranslationKey.AUTH_REMEMBER_OFF),
                remembered
            ),
            Component.text(t.get(TranslationKey.DIALOG_AUTH_REMEMBER_TIP), NexusDialogStyles.DARK_GRAY),
            p -> {
                p.performCommand("zn auth remember " + (remembered ? "off" : "on"));
                reopen.run();
            }
        ));

        if (player.hasPermission(dev.zellys.nexus.auth.AuthDataSubcommand.PERMISSION)) {
            actions.add(new DialogButton(
                "authdata",
                Component.text(t.get(TranslationKey.DIALOG_AUTHDATA_BTN), NexusDialogStyles.PASTEL_GOLD),
                Component.text(t.get(TranslationKey.DIALOG_AUTHDATA_TIP), NexusDialogStyles.DARK_GRAY),
                p -> showSensitiveLookup(plugin, bridge, p, reopen)
            ));
        }

        AntibotService antibot = AntibotModule.getService();
        if (antibot != null && AntibotModule.getCommand() != null && AntibotModule.getCommand().canUse(player)) {
            actions.add(new DialogButton(
                "antibot",
                Component.text(t.get(TranslationKey.DIALOG_AUTH_ANTIBOT_BTN), NexusDialogStyles.PASTEL_MINT),
                Component.text(t.get(TranslationKey.DIALOG_AUTH_ANTIBOT_TIP), NexusDialogStyles.DARK_GRAY),
                p -> {
                    DialogNavigation.cameFrom(p, "antibot", () -> show(plugin, p, backOrigin, customBack));
                    AntibotDialog.show(plugin, p, DialogOrigin.ADMIN_MENU);
                }
            ));
        }

        if (player.hasPermission(dev.zellys.nexus.auth.AuthDataSubcommand.PERMISSION)) {
            actions.add(new DialogButton(
                "recovery_overview",
                Component.text(t.get(TranslationKey.DIALOG_AUTH_OVERVIEW_BTN), NexusDialogStyles.PASTEL_GOLD),
                Component.text(t.get(TranslationKey.DIALOG_AUTH_OVERVIEW_TIP), NexusDialogStyles.DARK_GRAY),
                p -> RecoveryDialog.showOverview(plugin, p, reopen)
            ));
            actions.add(new DialogButton(
                "reset_cancel",
                Component.text(t.get(TranslationKey.DIALOG_AUTH_RESETCANCEL_BTN), NexusDialogStyles.PASTEL_GOLD),
                Component.text(t.get(TranslationKey.DIALOG_AUTH_RESETCANCEL_TIP), NexusDialogStyles.DARK_GRAY),
                p -> RecoveryDialog.showResetForm(plugin, p, true, reopen)
            ));
            actions.add(new DialogButton(
                "reset_access",
                Component.text(t.get(TranslationKey.DIALOG_AUTH_RESET_BTN), NexusDialogStyles.PASTEL_CORAL),
                Component.text(t.get(TranslationKey.DIALOG_AUTH_RESET_TIP), NexusDialogStyles.DARK_GRAY),
                p -> RecoveryDialog.showResetForm(plugin, p, false, reopen)
            ));
        }

        actions.add(new DialogButton(
            "logout",
            Component.text(t.get(TranslationKey.DIALOG_AUTH_LOGOUT_BTN), NexusDialogStyles.PASTEL_CORAL),
            Component.text(t.get(TranslationKey.DIALOG_AUTH_LOGOUT_TIP), NexusDialogStyles.DARK_GRAY),
            DialogActionGuard.onceClick("auth:logout", p -> {
                bridge.closeDialog(p);
                p.performCommand("zn auth logout");
            })
        ));

        actions.add(new DialogButton(
            "delete_account",
            Component.text(t.get(TranslationKey.DIALOG_AUTH_DELETE_BTN), NexusDialogStyles.PASTEL_CORAL, TextDecoration.BOLD),
            Component.text(t.get(TranslationKey.DIALOG_AUTH_DELETE_TIP), NexusDialogStyles.DARK_GRAY),
            p -> RecoveryDialog.showDelete(plugin, p, reopen)
        ));

        bridge.showMultiAction(player, title, dev.zellys.nexus.dialog.DialogChrome.framed(plugin.translator(), TranslationKey.DIALOG_AUTH_MENU_TITLE, org.bukkit.Material.TRIPWIRE_HOOK, body), dev.zellys.nexus.dialog.DialogChrome.withSettings(plugin, player, "auth", actions, () -> show(plugin, player, backOrigin, customBack)), exit, 2);
    }

    private static DialogButton buildExitButton(@NotNull ZellysNexus plugin, @NotNull DialogBridge bridge,
                                                @NotNull DialogOrigin backOrigin, @Nullable Runnable customBack) {
        return DialogNavigation.backButton(plugin, backOrigin, p -> {
            if (customBack != null) {
                customBack.run();
            } else if (backOrigin == DialogOrigin.ROOT_MENU) {
                UserMenuDialog.show(plugin, p, DialogOrigin.NONE);
            } else {
                bridge.closeDialog(p);
            }
        });
    }

    private static void showSetPassword(@NotNull ZellysNexus plugin, @NotNull DialogBridge bridge,
                                        @NotNull AuthService service, @NotNull Player player, @NotNull Runnable back) {
        Translator t = plugin.translator();
        DialogTextField field = new DialogTextField(
            "new_pw",
            Component.text(t.get(TranslationKey.DIALOG_AUTH_NEW_PW), NexusDialogStyles.SOFT_BLUE),
            "",
            Math.max(32, service.security().maxPasswordLength()),
            DialogTextField.DEFAULT_WIDTH,
            t.get(TranslationKey.DIALOG_SAVE)
        );
        DialogButton backBtn = DialogNavigation.backButton(plugin, DialogOrigin.AUTH, p -> back.run());
        bridge.showValueInput(
            player,
            Component.text(t.get(TranslationKey.DIALOG_AUTH_SET_PW_BTN), NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD),
            PrivacyWarning.add(t, List.of(DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_AUTH_SET_PW_TIP), NexusDialogStyles.SOFT_GRAY)))),
            field.asLocked(),
            raw -> {
                String pw = raw == null ? "" : raw.strip();
                if (pw.isEmpty()) {
                    back.run();
                    return;
                }
                AuthModule.runAsyncAuth(
                    plugin.getServer(),
                    player,
                    () -> service.setInitialPassword(player.getUniqueId(), pw),
                    result -> {
                        reportPasswordResult(t, service, player, result,
                            TranslationKey.AUTH_PASSWORD_CHANGED, TranslationKey.AUTH_PASSWORD_MISMATCH);
                        back.run();
                    }
                );
            },
            backBtn
        );
    }

    private static void showChangePasswordOld(@NotNull ZellysNexus plugin, @NotNull DialogBridge bridge,
                                              @NotNull AuthService service, @NotNull Player player, @NotNull Runnable back) {
        Translator t = plugin.translator();
        boolean hadCode = service.hasRecoveryCode(player.getUniqueId());
        int maxLen = Math.max(32, service.security().maxPasswordLength());
        DialogTextField oldField = new DialogTextField(
            "old_pw",
            Component.text(t.get(TranslationKey.DIALOG_AUTH_OLD_PW), NexusDialogStyles.SOFT_BLUE),
            "",
            maxLen,
            DialogTextField.DEFAULT_WIDTH,
            t.get(TranslationKey.DIALOG_NEXT)
        );
        DialogButton backBtn = DialogNavigation.backButton(plugin, DialogOrigin.AUTH, p -> back.run());
        bridge.showValueInput(
            player,
            Component.text(t.get(TranslationKey.DIALOG_AUTH_CHANGE_PW_BTN), NexusDialogStyles.PASTEL_PURPLE, TextDecoration.BOLD),
            PrivacyWarning.add(t, List.of(DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_AUTH_CHANGE_PW_TIP), NexusDialogStyles.SOFT_GRAY)))),
            oldField.asLocked(),
            rawOld -> {
                String oldPw = rawOld == null ? "" : rawOld.strip();
                if (oldPw.isEmpty()) {
                    back.run();
                    return;
                }
                DialogTextField newField = new DialogTextField(
                    "new_pw",
                    Component.text(t.get(TranslationKey.DIALOG_AUTH_NEW_PW), NexusDialogStyles.SOFT_BLUE),
                    "",
                    maxLen,
                    DialogTextField.DEFAULT_WIDTH,
                    t.get(TranslationKey.DIALOG_SAVE)
                );
                bridge.showValueInput(
                    player,
                    Component.text(t.get(TranslationKey.DIALOG_AUTH_CHANGE_PW_BTN), NexusDialogStyles.PASTEL_PURPLE, TextDecoration.BOLD),
                    PrivacyWarning.add(t, List.of(DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_AUTH_NEW_PW), NexusDialogStyles.SOFT_GRAY)))),
                    newField.asLocked(),
                    rawNew -> {
                        String newPw = rawNew == null ? "" : rawNew.strip();
                        if (!newPw.isEmpty()) {
                            AuthModule.runAsyncAuth(
                                plugin.getServer(),
                                player,
                                () -> service.changePassword(player.getUniqueId(), oldPw, newPw),
                                result -> {
                                    reportPasswordResult(t, service, player, result,
                                        TranslationKey.AUTH_PASSWORD_CHANGED, TranslationKey.AUTH_PASSWORD_MISMATCH);
                                    if (hadCode && result == AuthService.AuthResult.OK) {
                                        Messages.send(player, t, TranslationKey.AUTH_RECOVERY_CODES_DROPPED);
                                    }
                                    back.run();
                                }
                            );
                        } else {
                            back.run();
                        }
                    },
                    backBtn
                );
            },
            backBtn
        );
    }

    private static void showSensitiveLookup(@NotNull ZellysNexus plugin, @NotNull DialogBridge bridge,
                                            @NotNull Player player, @NotNull Runnable back) {
        Translator t = plugin.translator();
        DialogButton backBtn = DialogNavigation.backButton(plugin, DialogOrigin.AUTH, p -> back.run());
        Component title = Component.text(t.get(TranslationKey.DIALOG_AUTHDATA_BTN), NexusDialogStyles.PASTEL_GOLD, TextDecoration.BOLD);
        DialogTextField nameField = new DialogTextField("player",
            Component.text(t.get(TranslationKey.DIALOG_AUTHDATA_PLAYER), NexusDialogStyles.SOFT_BLUE),
            "", 16, DialogTextField.DEFAULT_WIDTH, t.get(TranslationKey.DIALOG_SAVE));
        bridge.showValueInput(player, title,
            List.of(DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_AUTHDATA_TIP), NexusDialogStyles.SOFT_GRAY))),
            nameField.asLocked(), rawName -> {
                String name = rawName == null ? "" : rawName.strip();
                if (name.isEmpty()) {
                    back.run();
                    return;
                }
                DialogTextField codeField = new DialogTextField("code",
                    Component.text(t.get(TranslationKey.DIALOG_AUTHDATA_CODE), NexusDialogStyles.SOFT_BLUE),
                    "", 64, DialogTextField.DEFAULT_WIDTH, t.get(TranslationKey.DIALOG_SAVE));
                bridge.showValueInput(player, title, List.of(), codeField.asLocked(), rawCode -> {
                    String code = rawCode == null ? "" : rawCode.strip();
                    if (!code.isEmpty()) {
                        player.performCommand("zn authdata view " + name + " " + code);
                    }
                    back.run();
                }, backBtn);
            }, backBtn);
    }

    private static void showSetPin(@NotNull ZellysNexus plugin, @NotNull DialogBridge bridge,
                                   @NotNull AuthService service, @NotNull Player player, @NotNull Runnable back) {
        Translator t = plugin.translator();
        DialogTextField field = new DialogTextField(
            "pin",
            Component.text(t.get(TranslationKey.DIALOG_AUTH_PIN_INPUT), NexusDialogStyles.SOFT_BLUE),
            "",
            16,
            DialogTextField.DEFAULT_WIDTH,
            t.get(TranslationKey.DIALOG_SAVE)
        );
        DialogButton backBtn = DialogNavigation.backButton(plugin, DialogOrigin.AUTH, p -> back.run());
        bridge.showValueInput(
            player,
            Component.text(t.get(TranslationKey.DIALOG_AUTH_PIN_BTN), NexusDialogStyles.SOFT_BLUE, TextDecoration.BOLD),
            PrivacyWarning.add(t, List.of(DialogBodyEntry.text(Component.text(t.get(TranslationKey.DIALOG_AUTH_STATUS_BODY, player.getName()), NexusDialogStyles.SOFT_GRAY)))),
            field.asLocked(),
            raw -> {
                String pin = raw == null ? "" : raw.strip();
                if (pin.isEmpty()) {
                    back.run();
                    return;
                }
                AuthModule.runAsyncAuth(
                    plugin.getServer(),
                    player,
                    () -> service.setPin(player.getUniqueId(), pin),
                    result -> {
                        if (result == AuthService.AuthResult.PIN_FORMAT) {
                            Messages.send(player, t, TranslationKey.AUTH_PIN_FORMAT, service.pinMinLength(), service.pinMaxLength());
                        } else {
                            Messages.send(player, t, TranslationKey.AUTH_PIN_SET);
                        }
                        back.run();
                    }
                );
            },
            backBtn
        );
    }

    private static void reportPasswordResult(@NotNull Translator t, @NotNull AuthService service,
                                             @NotNull Player player, @NotNull AuthService.AuthResult result,
                                             @NotNull TranslationKey okKey, @NotNull TranslationKey wrongKey) {
        switch (result) {
            case OK -> Messages.send(player, t, okKey);
            case NOT_REGISTERED -> Messages.send(player, t, TranslationKey.AUTH_NOT_REGISTERED);
            case ALREADY_REGISTERED -> Messages.send(player, t, TranslationKey.AUTH_PASSWORD_ALREADY_SET);
            case LOCKED_OUT -> {
                long remaining = service.security().checkLock(player.getUniqueId(), AuthModule.address(player)).remainingSeconds();
                Messages.send(player, t, TranslationKey.AUTH_TOO_MANY_ATTEMPTS, remaining);
            }
            case WRONG_PASSWORD -> Messages.send(player, t, wrongKey);
            case WEAK_PASSWORD -> Messages.send(player, t, TranslationKey.AUTH_WEAK_PASSWORD);
            case LONG_PASSWORD -> Messages.send(player, t, TranslationKey.AUTH_LONG_PASSWORD, service.security().maxPasswordLength());
            default -> Messages.send(player, t, TranslationKey.AUTH_SHORT_PASSWORD, service.security().minPasswordLength());
        }
    }
}
