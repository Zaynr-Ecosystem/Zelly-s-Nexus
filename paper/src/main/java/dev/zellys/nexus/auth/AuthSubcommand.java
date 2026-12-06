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

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.command.SubcommandHandler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public final class AuthSubcommand implements SubcommandHandler {
    static final String PLAYER_PERMISSION = "zn.auth.player";
    static final String ADMIN_PERMISSION = "zn.auth.admin";
    static final Set<String> PRE_LOGIN = Set.of("login", "register", "form", "menu", "recover");
    private static final Set<String> ADMIN = Set.of("delacc", "premium", "passwordonly", "autodetect", "getlogs", "admin");
    private static final List<String> SUBCOMMANDS = Arrays.asList(
            "register", "login", "logout", "unregister", "delacc", "setpassword", "changepassword",
            "recovery", "totp", "pin", "remember",
            "premium", "passwordonly", "autodetect", "getlogs", "admin", "form", "menu", "antibot"
    );

    private final Supplier<Translator> translators;
    private final AuthService service;
    private final Server server;
    private final dev.zellys.nexus.dialog.DialogManager dialogs;
    private final PremiumVerifier verifier;
    private final AuthWorldManager worldManager;
    private java.util.function.Consumer<Player> signedOut = player -> { };
    private Supplier<AdminAccess> adminAccess = () -> null;
    private static final int OVERVIEW_PAGE = 15;

    public AuthSubcommand(Supplier<Translator> translators, AuthService service, Server server,
                          dev.zellys.nexus.dialog.DialogManager dialogs, PremiumVerifier verifier) {
        this(translators, service, server, dialogs, verifier, null);
    }

    public AuthSubcommand(Supplier<Translator> translators, AuthService service, Server server,
                          dev.zellys.nexus.dialog.DialogManager dialogs, PremiumVerifier verifier,
                          AuthWorldManager worldManager) {
        this.translators = translators;
        this.service = service;
        this.server = server;
        this.dialogs = dialogs;
        this.verifier = verifier;
        this.worldManager = worldManager;
    }

    /** The admin access code that guards the reset, forced sign-in and overview commands. */
    public void useAdminAccess(Supplier<AdminAccess> access) {
        this.adminAccess = access;
    }

    private dev.zellys.nexus.ZellysNexus nexus() {
        return server != null && server.getPluginManager() != null
                && server.getPluginManager().getPlugin("ZellysNexus") instanceof dev.zellys.nexus.ZellysNexus zn ? zn : null;
    }

    /** Runs for a player whose session just ended, so they are asked to sign in again. */
    void onSignOut(java.util.function.Consumer<Player> action) {
        this.signedOut = action;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator translator = translators.get();
        if (!(source.getSender() instanceof Player player)) {
            if (!PrivilegeCheck.isConsole(source.getSender())) {
                Messages.send(source.getSender(), translator, TranslationKey.CMD_NO_PERMISSION);
            } else if (args.length >= 2 && "admin".equalsIgnoreCase(args[0])) {
                adminRecovery(source.getSender(), args);
            } else {
                Messages.send(source.getSender(), translator, TranslationKey.CMD_PLAYER_ONLY);
            }
            return;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (dialogs != null && dialogs.useDialogs() && server != null && server.getPluginManager() != null
                    && server.getPluginManager().getPlugin("ZellysNexus") instanceof dev.zellys.nexus.ZellysNexus nexus) {
                dev.zellys.nexus.dialog.AuthDialog.show(nexus, player, dev.zellys.nexus.dialog.DialogOrigin.NONE);
                return;
            }
            if (!service.isAuthed(player.getUniqueId(), AuthModule.address(player))) {
                boolean registered = service.hasAccount(player.getUniqueId());
                Messages.send(player, translator, registered ? TranslationKey.AUTH_NEED_LOGIN : TranslationKey.AUTH_NEED_REGISTER);
                return;
            }
            Messages.send(player, translator, TranslationKey.AUTH_USAGE);
            return;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        boolean preLoginRecoveryReset = "recovery".equals(sub) && args.length >= 2 && "reset".equalsIgnoreCase(args[1]);
        if (!PRE_LOGIN.contains(sub) && !preLoginRecoveryReset && !service.isAuthed(player.getUniqueId(), AuthModule.address(player))) {
            boolean registered = service.hasAccount(player.getUniqueId());
            Messages.send(player, translator, registered ? TranslationKey.AUTH_NEED_LOGIN : TranslationKey.AUTH_NEED_REGISTER);
            return;
        }
        boolean selfPremium = sub.equals("premium") && args.length == 1;
        if (ADMIN.contains(sub) && !selfPremium && !player.hasPermission(ADMIN_PERMISSION)) {
            Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
            return;
        }
        switch (sub) {
            case "register":
                if (args.length != 2) {
                    Messages.send(player, translator, TranslationKey.AUTH_REGISTER_USAGE);
                    return;
                }
                String regPass = args[1];
                String regAddr = AuthModule.address(player);
                String regName = player.getName();
                AuthModule.runAsyncAuth(server, player,
                        () -> service.register(player.getUniqueId(), regAddr, regPass, regName),
                        result -> {
                            switch (result) {
                                case OK -> {
                                    Messages.send(player, translator, TranslationKey.AUTH_REGISTERED);
                                    org.bukkit.plugin.Plugin nexusPlugin = server != null && server.getPluginManager() != null
                                            ? server.getPluginManager().getPlugin("ZellysNexus")
                                            : null;
                                    dev.zellys.nexus.ZellysNexus nexus = nexusPlugin instanceof dev.zellys.nexus.ZellysNexus zn ? zn : null;
                                    AuthModule.onLoginSuccess(nexus, player);
                                }
                                case ALREADY_REGISTERED -> Messages.send(player, translator, TranslationKey.AUTH_ALREADY_REGISTERED);
                                case TOO_MANY_ACCOUNTS -> Messages.send(player, translator, TranslationKey.AUTH_TOO_MANY_ACCOUNTS);
                                case WEAK_PASSWORD -> Messages.send(player, translator, TranslationKey.AUTH_WEAK_PASSWORD);
                                case LONG_PASSWORD -> Messages.send(player, translator, TranslationKey.AUTH_LONG_PASSWORD, service.security().maxPasswordLength());
                                default -> Messages.send(player, translator, TranslationKey.AUTH_SHORT_PASSWORD, service.security().minPasswordLength());
                            }
                        });
                break;
            case "login":
                if (args.length < 2 || args.length > 4) {
                    Messages.send(player, translator, TranslationKey.AUTH_LOGIN_USAGE);
                    return;
                }
                String totp = args.length > 2 ? args[2] : null;
                String pin = args.length > 3 ? args[3] : null;
                if (args.length == 3 && !service.requiresTotp(player.getUniqueId())
                        && service.requiresPin(player.getUniqueId())) {
                    pin = args[2];
                    totp = null;
                }
                String loginPass = args[1];
                String loginAddr = AuthModule.address(player);
                String finalTotp = totp;
                String finalPin = pin;
                AuthModule.runAsyncAuth(server, player,
                        () -> service.login(player.getUniqueId(), loginAddr, loginPass, finalTotp, finalPin),
                        result -> {
                            switch (result) {
                                case OK -> {
                                    Messages.send(player, translator, TranslationKey.AUTH_LOGGED_IN);
                                    org.bukkit.plugin.Plugin nexusPlugin = server != null && server.getPluginManager() != null
                                            ? server.getPluginManager().getPlugin("ZellysNexus")
                                            : null;
                                    dev.zellys.nexus.ZellysNexus nexus = nexusPlugin instanceof dev.zellys.nexus.ZellysNexus zn ? zn : null;
                                    AuthModule.onLoginSuccess(nexus, player);
                                }
                                case NOT_REGISTERED -> Messages.send(player, translator, TranslationKey.AUTH_NOT_REGISTERED);
                                case LOCKED_OUT -> {
                                    AuthSecurity.LockStatus lock = service.security().checkLock(player.getUniqueId(), loginAddr);
                                    Messages.send(player, translator, TranslationKey.AUTH_TOO_MANY_ATTEMPTS, lock.remainingSeconds());
                                }
                                case TOTP_REQUIRED -> Messages.send(player, translator, TranslationKey.AUTH_TOTP_REQUIRED);
                                case TOTP_INVALID -> Messages.send(player, translator, TranslationKey.AUTH_TOTP_INVALID);
                                case PIN_REQUIRED -> Messages.send(player, translator, TranslationKey.AUTH_PIN_REQUIRED);
                                case PIN_INVALID -> Messages.send(player, translator, TranslationKey.AUTH_PIN_INVALID);
                                default -> Messages.send(player, translator, TranslationKey.AUTH_WRONG_PASSWORD);
                            }
                        });
                break;
            case "logout":
                service.logout(player.getUniqueId());
                if (worldManager != null) {
                    worldManager.handleUnauthedJoin(player);
                }
                Messages.send(player, translator, TranslationKey.AUTH_LOGGED_OUT);
                signedOut.accept(player);
                break;
            case "unregister":
                if (args.length != 2) {
                    Messages.send(player, translator, TranslationKey.AUTH_USAGE);
                    return;
                }
                unregister(player, args[1]);
                break;
            case "delacc":
                if (args.length != 2) {
                    Messages.send(player, translator, TranslationKey.AUTH_ADMIN_USAGE);
                    return;
                }
                Player targetDel = server.getPlayer(args[1]);
                java.util.UUID deleteId = targetDel != null ? targetDel.getUniqueId() : server.getOfflinePlayer(args[1]).getUniqueId();
                if (service.deleteAccount(deleteId) == AuthService.AuthResult.OK) {
                    Messages.send(player, translator, TranslationKey.AUTH_ACCOUNT_DELETED, args[1]);
                    if (targetDel != null) {
                        signedOut.accept(targetDel);
                    }
                } else {
                    Messages.send(player, translator, TranslationKey.AUTHDATA_NO_ACCOUNT, args[1]);
                }
                break;
            case "setpassword":
                if (args.length != 2) {
                    Messages.send(player, translator, TranslationKey.AUTH_SETPASSWORD_USAGE);
                    return;
                }
                String initialPass = args[1];
                AuthModule.runAsyncAuth(server, player,
                        () -> service.setInitialPassword(player.getUniqueId(), initialPass),
                        result -> reportPasswordUpdate(translator, player, result, TranslationKey.AUTH_PASSWORD_CHANGED, TranslationKey.AUTH_PASSWORD_MISMATCH));
                break;
            case "changepassword":
                if (args.length != 3) {
                    Messages.send(player, translator, TranslationKey.AUTH_USAGE);
                    return;
                }
                String oldPass = args[1];
                String newPass = args[2];
                boolean hadCode = service.hasRecoveryCode(player.getUniqueId());
                AuthModule.runAsyncAuth(server, player,
                        () -> service.changePassword(player.getUniqueId(), oldPass, newPass),
                        result -> {
                            reportPasswordUpdate(translator, player, result, TranslationKey.AUTH_PASSWORD_CHANGED, TranslationKey.AUTH_PASSWORD_MISMATCH);
                            if (hadCode && result == AuthService.AuthResult.OK) {
                                Messages.send(player, translator, TranslationKey.AUTH_RECOVERY_CODES_DROPPED);
                            }
                        });
                break;
            case "recover":
                if (dialogs != null && dialogs.useDialogs() && nexus() != null) {
                    dev.zellys.nexus.dialog.RecoveryDialog.showRecover(nexus(), player, () -> AuthForm.show(translator, service, player));
                } else {
                    Messages.send(player, translator, TranslationKey.AUTH_RECOVER_USAGE);
                }
                break;
            case "recovery":
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.AUTH_RECOVERY_USAGE);
                    return;
                }
                if ("generate".equalsIgnoreCase(args[1]) && args.length == 3) {
                    String genPass = args[2];
                    String genIp = AuthModule.address(player);
                    AuthModule.runAsyncAuth(server, player,
                            () -> service.issueRecoveryCode(player.getUniqueId(), genIp, genPass),
                            outcome -> {
                                if (outcome.result() == AuthService.AuthResult.OK) {
                                    dev.zellys.nexus.ZellysNexus nexus = nexus();
                                    if (nexus != null && dialogs != null && dialogs.useDialogs()) {
                                        dev.zellys.nexus.dialog.RecoveryDialog.showCode(nexus, player, outcome.code(),
                                                TranslationKey.DIALOG_AUTH_CODE_TITLE, () -> { });
                                    } else {
                                        Messages.send(player, translator, TranslationKey.AUTH_RECOVERY_GENERATED, outcome.code());
                                    }
                                } else {
                                    reportPasswordUpdate(translator, player, outcome.result(),
                                            TranslationKey.AUTH_RECOVERY_GENERATED, TranslationKey.AUTH_WRONG_PASSWORD);
                                }
                            });
                } else if ("status".equalsIgnoreCase(args[1])) {
                    AuthService.RecoveryStatus status = service.recoveryStatus(player.getUniqueId());
                    Messages.send(player, translator, TranslationKey.AUTH_RECOVERY_STATUS,
                            translator.get(status.active() ? TranslationKey.STATE_ENABLED : TranslationKey.STATE_NONE),
                            stamp(translator, status.createdAt()), stamp(translator, status.usedAt()));
                } else if ("generate".equalsIgnoreCase(args[1])) {
                    Messages.send(player, translator, TranslationKey.AUTH_RECOVERY_USAGE);
                } else if ("reset".equalsIgnoreCase(args[1]) && args.length == 4) {
                    String recoveryCode = args[2];
                    String resetPass = args[3];
                    String ip = AuthModule.address(player);
                    AuthModule.runAsyncAuth(server, player,
                            () -> service.recoverWithCode(player.getUniqueId(), ip, recoveryCode, resetPass),
                            result -> {
                                if (result == AuthService.AuthResult.LOCKED_OUT) {
                                    AuthSecurity.LockStatus lock = service.security().checkLock(player.getUniqueId(), ip);
                                    Messages.send(player, translator, TranslationKey.AUTH_TOO_MANY_ATTEMPTS, lock.remainingSeconds());
                                } else {
                                    reportPasswordUpdate(translator, player, result, TranslationKey.AUTH_RECOVERY_RESET_OK, TranslationKey.AUTH_RECOVERY_INVALID);
                                }
                            });
                } else {
                    Messages.send(player, translator, TranslationKey.AUTH_RECOVERY_USAGE);
                }
                break;
            case "totp":
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.AUTH_TOTP_USAGE);
                    return;
                }
                if (args[1].equalsIgnoreCase("setup")) {
                    String secret = service.setupTotp(player.getUniqueId());
                    if (nexus() != null && dialogs != null && dialogs.useDialogs()) {
                        dev.zellys.nexus.dialog.RecoveryDialog.showTotpKey(nexus(), player, service, secret, () -> { });
                    } else {
                        Messages.send(player, translator, TranslationKey.AUTH_TOTP_SETUP, secret);
                    }
                } else if (args[1].equalsIgnoreCase("confirm")) {
                    if (args.length == 3 && service.confirmTotp(player.getUniqueId(), args[2])) {
                        Messages.send(player, translator, TranslationKey.AUTH_TOTP_ENABLED);
                    } else {
                        Messages.send(player, translator, TranslationKey.AUTH_TOTP_INVALID);
                    }
                } else if (args[1].equalsIgnoreCase("disable") && args.length == 3) {
                    String offPass = args[2];
                    String offIp = AuthModule.address(player);
                    AuthModule.runAsyncAuth(server, player,
                            () -> service.disableTotp(player.getUniqueId(), offIp, offPass),
                            result -> reportPasswordUpdate(translator, player, result,
                                    TranslationKey.AUTH_TOTP_DISABLED, TranslationKey.AUTH_WRONG_PASSWORD));
                } else {
                    Messages.send(player, translator, TranslationKey.AUTH_TOTP_USAGE);
                }
                break;
            case "pin":
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.AUTH_PIN_USAGE);
                    return;
                }
                if (args[1].equalsIgnoreCase("set")) {
                    if (args.length == 3) {
                        String newPin = args[2];
                        AuthModule.runAsyncAuth(server, player,
                                () -> service.setPin(player.getUniqueId(), newPin),
                                result -> {
                                    if (result == AuthService.AuthResult.PIN_FORMAT) {
                                        Messages.send(player, translator, TranslationKey.AUTH_PIN_FORMAT,
                                                service.pinMinLength(), service.pinMaxLength());
                                    } else {
                                        reportPasswordUpdate(translator, player, result,
                                                TranslationKey.AUTH_PIN_SET, TranslationKey.AUTH_WRONG_PASSWORD);
                                    }
                                });
                    } else {
                        Messages.send(player, translator, TranslationKey.AUTH_PIN_USAGE);
                    }
                } else if (args[1].equalsIgnoreCase("verify")) {
                    if (args.length == 3) {
                        String verifyPin = args[2];
                        AuthModule.runAsyncAuth(server, player,
                                () -> service.verifyPin(player.getUniqueId(), verifyPin),
                                verified -> {
                                    if (verified) {
                                        Messages.send(player, translator, TranslationKey.AUTH_PIN_VERIFIED);
                                    } else {
                                        AuthSecurity.LockStatus lock = service.security().checkLock(player.getUniqueId(), AuthModule.address(player));
                                        if (lock.locked()) {
                                            Messages.send(player, translator, TranslationKey.AUTH_TOO_MANY_ATTEMPTS, lock.remainingSeconds());
                                        } else {
                                            Messages.send(player, translator, TranslationKey.AUTH_PIN_INVALID);
                                        }
                                    }
                                });
                    } else {
                        Messages.send(player, translator, TranslationKey.AUTH_PIN_INVALID);
                    }
                } else if (args[1].equalsIgnoreCase("reset") && args.length == 3) {
                    String pinPass = args[2];
                    String pinIp = AuthModule.address(player);
                    AuthModule.runAsyncAuth(server, player,
                            () -> service.resetPin(player.getUniqueId(), pinIp, pinPass),
                            result -> reportPasswordUpdate(translator, player, result,
                                    TranslationKey.AUTH_PIN_RESET, TranslationKey.AUTH_WRONG_PASSWORD));
                } else {
                    Messages.send(player, translator, TranslationKey.AUTH_PIN_USAGE);
                }
                break;
            case "remember":
                if (args.length == 2) {
                    boolean on = args[1].equalsIgnoreCase("on");
                    service.setRemember(player.getUniqueId(), on);
                    Messages.send(player, translator, on ? TranslationKey.AUTH_REMEMBER_ON : TranslationKey.AUTH_REMEMBER_OFF);
                } else {
                    Messages.send(player, translator, TranslationKey.AUTH_USAGE);
                }
                break;
            case "premium":
                if (args.length == 1) {
                    if (!verifier.verificationPathActive(server.getOnlineMode())) {
                        Messages.send(player, translator, TranslationKey.AUTH_PREMIUM_UNAVAILABLE);
                        return;
                    }
                    if (!verifier.verify(player.getUniqueId(), player.getName(), server.getOnlineMode()).verified()) {
                        Messages.send(player, translator, TranslationKey.AUTH_PREMIUM_NOT_VERIFIED);
                        return;
                    }
                    service.setPremium(player.getUniqueId(), player.getName());
                    Messages.send(player, translator, TranslationKey.AUTH_PREMIUM_SELF_SET);
                } else if (args.length == 2) {
                    Player target = server.getPlayer(args[1]);
                    if (target != null) {
                        service.setPremium(target.getUniqueId(), player.getName());
                        Messages.send(player, translator, TranslationKey.AUTH_PREMIUM_SET, args[1]);
                    } else {
                        Messages.send(player, translator, TranslationKey.AUTH_PLAYER_OFFLINE, args[1]);
                    }
                } else {
                    Messages.send(player, translator, TranslationKey.AUTH_USAGE);
                }
                break;
            case "passwordonly":
                if (args.length == 2) {
                    Player target = server.getPlayer(args[1]);
                    if (target != null) {
                        service.setPasswordOnly(target.getUniqueId(), player.getName());
                        Messages.send(player, translator, TranslationKey.AUTH_PASSWORD_ONLY_SET, args[1]);
                    } else {
                        Messages.send(player, translator, TranslationKey.AUTH_PLAYER_OFFLINE, args[1]);
                    }
                } else {
                    Messages.send(player, translator, TranslationKey.AUTH_ADMIN_USAGE);
                }
                break;
            case "autodetect":
                if (args.length == 2) {
                    Player target = server.getPlayer(args[1]);
                    if (target != null) {
                        service.setAutoDetect(target.getUniqueId(), player.getName());
                        Messages.send(player, translator, TranslationKey.AUTH_AUTODETECT_SET, args[1]);
                    } else {
                        Messages.send(player, translator, TranslationKey.AUTH_PLAYER_OFFLINE, args[1]);
                    }
                } else {
                    Messages.send(player, translator, TranslationKey.AUTH_ADMIN_USAGE);
                }
                break;
            case "getlogs":
                if (args.length == 2) {
                    Player target = server.getPlayer(args[1]);
                    if (target != null) {
                        List<String> logs = service.getLogs(target.getUniqueId());
                        if (logs.isEmpty()) {
                            Messages.send(player, translator, TranslationKey.AUTH_LOGS_EMPTY);
                        } else {
                            Messages.send(player, translator, TranslationKey.AUTH_LOGS_HEADER, args[1]);
                            for (String log : logs) {
                                Messages.send(player, translator, TranslationKey.AUTH_LOGS_ENTRY, log);
                            }
                        }
                    } else {
                        Messages.send(player, translator, TranslationKey.AUTH_PLAYER_OFFLINE, args[1]);
                    }
                } else {
                    Messages.send(player, translator, TranslationKey.AUTH_ADMIN_USAGE);
                }
                break;
            case "admin":
                if (args.length < 2) {
                    Messages.send(player, translator, TranslationKey.AUTH_ADMIN_USAGE);
                    return;
                }
                if (args[1].equalsIgnoreCase("reload")) {
                    service.reload();
                    Messages.send(player, translator, TranslationKey.AUTH_ADMIN_RELOADED);
                } else if (args[1].equalsIgnoreCase("purge")) {
                    int days = args.length == 3 ? Integer.parseInt(args[2]) : 30;
                    int count = service.purgeInactive(days);
                    Messages.send(player, translator, TranslationKey.AUTH_ADMIN_PURGED, count);
                } else if (Set.of("reset", "resetcancel", "forcelogin", "recovery").contains(args[1].toLowerCase(Locale.ROOT))) {
                    adminRecovery(player, args);
                } else {
                    Messages.send(player, translator, TranslationKey.AUTH_ADMIN_USAGE);
                }
                break;
            case "antibot":
                SubcommandHandler antibot = dev.zellys.nexus.antibot.AntibotModule.getCommand();
                if (antibot == null) {
                    Messages.send(player, translator, TranslationKey.CMD_UNKNOWN_SUB, sub);
                    return;
                }
                if (!antibot.canUse(player)) {
                    Messages.send(player, translator, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                antibot.execute(source, Arrays.copyOfRange(args, 1, args.length));
                break;
            case "form":
                if (dialogs != null && dialogs.useDialogs()) {
                    AuthForm.show(translator, service, player);
                } else {
                    Messages.send(player, translator, TranslationKey.AUTH_USAGE);
                }
                break;
            default:
                Messages.send(player, translator, TranslationKey.AUTH_USAGE);
                break;
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (!(source.getSender() instanceof Player player)) {
            return args.length >= 1 && "admin".equalsIgnoreCase(args[0]) ? adminSuggest(args) : args.length <= 1
                    ? SubcommandHandler.matching(List.of("admin"), args.length == 0 ? new String[] {""} : args, 0) : List.of();
        }
        boolean authed = service.isAuthed(player.getUniqueId(), AuthModule.address(player));
        if (!authed) {
            // Before login only the one step left is offered, then what to type after it.
            boolean registered = service.hasAccount(player.getUniqueId());
            String step = registered ? "login" : "register";
            if (args.length <= 1) {
                return SubcommandHandler.matching(registered ? List.of(step, "recover") : List.of(step),
                        args.length == 0 ? new String[] {""} : args, 0);
            }
            return args.length == 2 && step.equalsIgnoreCase(args[0]) && args[1].isEmpty() ? List.of("<password>") : List.of();
        }
        if (args.length <= 1) {
            List<String> visible = new ArrayList<>();
            for (String sub : SUBCOMMANDS) {
                if (canSee(player, sub)) {
                    visible.add(sub);
                }
            }
            return SubcommandHandler.matching(visible, args.length == 0 ? new String[] {""} : args, 0);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (!canSee(player, sub)) {
            return List.of();
        }
        return switch (sub) {
            case "recovery" -> SubcommandHandler.matching(List.of("generate", "reset", "status"), args, 1);
            case "totp" -> SubcommandHandler.matching(List.of("setup", "confirm", "disable"), args, 1);
            case "pin" -> SubcommandHandler.matching(List.of("set", "verify", "reset"), args, 1);
            case "remember" -> SubcommandHandler.matching(List.of("on", "off"), args, 1);
            case "login" -> List.of();
            case "premium" -> args.length == 2 && player.hasPermission(ADMIN_PERMISSION)
                    ? SubcommandHandler.players(args, 1)
                    : List.of();
            case "form", "menu" -> List.of();
            case "unregister" -> player.hasPermission(ADMIN_PERMISSION) ? SubcommandHandler.players(args, 1) : List.of();
            case "delacc", "passwordonly", "autodetect", "getlogs" -> SubcommandHandler.players(args, 1);
            case "admin" -> adminSuggest(args);
            case "antibot" -> {
                SubcommandHandler antibot = dev.zellys.nexus.antibot.AntibotModule.getCommand();
                yield antibot != null ? antibot.suggest(source, Arrays.copyOfRange(args, 1, args.length)) : List.of();
            }
            default -> List.of();
        };
    }

    @Override
    public String permission() {
        return PLAYER_PERMISSION;
    }

    @Override
    public boolean allowConsole() {
        return true;
    }

    @Override
    public boolean openBeforeLogin() {
        return true;
    }

    private void reportPasswordUpdate(Translator translator, Player player, AuthService.AuthResult result,
                                      TranslationKey okKey, TranslationKey wrongKey) {
        switch (result) {
            case OK -> Messages.send(player, translator, okKey);
            case NOT_REGISTERED -> Messages.send(player, translator, TranslationKey.AUTH_NOT_REGISTERED);
            case ALREADY_REGISTERED -> Messages.send(player, translator, TranslationKey.AUTH_PASSWORD_ALREADY_SET);
            case LOCKED_OUT -> {
                AuthSecurity.LockStatus lock = service.security().checkLock(player.getUniqueId(), AuthModule.address(player));
                Messages.send(player, translator, TranslationKey.AUTH_TOO_MANY_ATTEMPTS, lock.remainingSeconds());
            }
            case WRONG_PASSWORD -> Messages.send(player, translator, wrongKey);
            case WEAK_PASSWORD -> Messages.send(player, translator, TranslationKey.AUTH_WEAK_PASSWORD);
            case LONG_PASSWORD -> Messages.send(player, translator, TranslationKey.AUTH_LONG_PASSWORD, service.security().maxPasswordLength());
            default -> Messages.send(player, translator, TranslationKey.AUTH_SHORT_PASSWORD, service.security().minPasswordLength());
        }
    }

    private static final List<String> ADMIN_SUBS = List.of("reload", "purge", "forcelogin", "reset", "resetcancel", "recovery");

    private Collection<String> adminSuggest(String[] args) {
        if (args.length == 3 && Set.of("forcelogin", "reset", "resetcancel").contains(args[1].toLowerCase(Locale.ROOT))) {
            return SubcommandHandler.players(args, 2);
        }
        return SubcommandHandler.matching(ADMIN_SUBS, args, 1);
    }

    /** "never" for no time, otherwise the date and time in UTC. */
    static String stamp(Translator translator, long epochSeconds) {
        return epochSeconds <= 0 ? translator.get(TranslationKey.AUTH_RECOVERY_NEVER) : AuthService.formatTime(epochSeconds);
    }

    /** Removes the player's own account after checking the password; the command and the "Delete my account" button share it. */
    public void unregister(Player player, String unregPass) {
        Translator translator = translators.get();
        AuthModule.runAsyncAuth(server, player,
                () -> service.unregister(player.getUniqueId(), unregPass),
                result -> {
                    switch (result) {
                        case OK -> {
                            Messages.send(player, translator, TranslationKey.AUTH_UNREGISTERED);
                            signedOut.accept(player);
                        }
                        case NOT_REGISTERED -> Messages.send(player, translator, TranslationKey.AUTH_NOT_REGISTERED);
                        case LOCKED_OUT -> {
                            AuthSecurity.LockStatus lock = service.security().checkLock(player.getUniqueId(), AuthModule.address(player));
                            Messages.send(player, translator, TranslationKey.AUTH_TOO_MANY_ATTEMPTS, lock.remainingSeconds());
                        }
                        default -> Messages.send(player, translator, TranslationKey.AUTH_WRONG_PASSWORD);
                    }
                });
    }

    /** Reset, cancel and forced sign-in of another account, and the recovery overview. Console needs no access code. */
    public void adminRecovery(CommandSender sender, String[] args) {
        Translator translator = translators.get();
        String sub = args[1].toLowerCase(Locale.ROOT);
        boolean console = PrivilegeCheck.isConsole(sender);
        if (!console && !(sender instanceof Player && sender.hasPermission(ADMIN_PERMISSION))) {
            Messages.send(sender, translator, TranslationKey.CMD_NO_PERMISSION);
            return;
        }
        if (sub.equals("recovery")) {
            overview(sender, translator, args.length > 2 ? args[2] : "1");
            return;
        }
        if (args.length < 3 || args.length > 4 || (!console && args.length != 4)) {
            Messages.send(sender, translator, console ? TranslationKey.AUTH_RESET_CONSOLE_USAGE : TranslationKey.AUTH_RESET_USAGE);
            return;
        }
        String actor = sender.getName();
        String name = args[2];
        String action = "admin-" + sub;
        if (!console) {
            AdminAccess access = adminAccess.get();
            AdminAccess.Result result = access == null ? AdminAccess.Result.NOT_SET : access.verify(actor, args[3]);
            if (result != AdminAccess.Result.GRANTED) {
                service.auditEvent(actor, action, name, result.name());
                Messages.send(sender, translator, result == AdminAccess.Result.LOCKED ? TranslationKey.AUTHDATA_LOCKED
                        : result == AdminAccess.Result.NOT_SET ? TranslationKey.AUTHDATA_NOT_SET : TranslationKey.AUTHDATA_DENIED);
                return;
            }
        }
        Player online = server.getPlayer(name);
        if (sub.equals("forcelogin") && online == null) {
            service.auditEvent(actor, action, name, "OFFLINE");
            Messages.send(sender, translator, TranslationKey.AUTH_PLAYER_OFFLINE, name);
            return;
        }
        OfflinePlayer target = online != null ? online : server.getOfflinePlayer(name);
        UUID id = target.getUniqueId();
        if (!console && id.equals(((Player) sender).getUniqueId())) {
            service.auditEvent(actor, action, name, "SELF");
            Messages.send(sender, translator, TranslationKey.AUTH_RESET_SELF);
            return;
        }
        if (!console && PrivilegeCheck.of(server).privileged(target, online)) {
            service.auditEvent(actor, action, name, "OPERATOR_CONSOLE_ONLY");
            Messages.send(sender, translator, TranslationKey.AUTH_RESET_OPERATOR, name);
            return;
        }
        if (!service.hasAccount(id)) {
            service.auditEvent(actor, action, name, "NO_ACCOUNT");
            Messages.send(sender, translator, TranslationKey.AUTHDATA_NO_ACCOUNT, name);
            return;
        }
        switch (sub) {
            case "reset" -> {
                AuthService.CodeResult issued = service.issueAdminReset(id, actor);
                long minutes = service.adminCodeMinutes();
                dev.zellys.nexus.ZellysNexus nexus = nexus();
                if (sender instanceof Player admin && nexus != null && dialogs != null && dialogs.useDialogs()) {
                    dev.zellys.nexus.dialog.RecoveryDialog.showResetCode(nexus, admin, name, issued.code(), minutes);
                } else {
                    Messages.send(sender, translator, TranslationKey.AUTH_RESET_ISSUED, name, minutes, issued.code());
                }
            }
            case "resetcancel" -> {
                boolean cancelled = service.cancelAdminReset(id, actor);
                Messages.send(sender, translator, cancelled ? TranslationKey.AUTH_RESET_CANCELLED : TranslationKey.AUTH_RESET_NONE, name);
            }
            default -> {
                if (online == null) {
                    service.auditEvent(actor, action, name, "OFFLINE");
                    Messages.send(sender, translator, TranslationKey.AUTH_PLAYER_OFFLINE, name);
                    return;
                }
                service.forceLogin(id, AuthModule.address(online));
                service.auditEvent(actor, action, name, "OK");
                dev.zellys.nexus.ZellysNexus nexus = nexus();
                if (nexus != null) {
                    dev.zellys.nexus.thread.ThreadRouter.owner(nexus, online, () -> AuthModule.onLoginSuccess(nexus, online));
                } else {
                    AuthModule.onLoginSuccess(null, online);
                }
                Messages.send(sender, translator, TranslationKey.AUTH_ADMIN_FORCELOGIN, name);
            }
        }
    }

    private void overview(CommandSender sender, Translator translator, String pageArg) {
        List<AuthService.RecoveryRow> rows = service.recoveryOverview();
        if (rows.isEmpty()) {
            Messages.send(sender, translator, TranslationKey.AUTH_OVERVIEW_EMPTY);
            return;
        }
        int pages = (rows.size() + OVERVIEW_PAGE - 1) / OVERVIEW_PAGE;
        int page = 1;
        try {
            page = Math.max(1, Math.min(pages, Integer.parseInt(pageArg)));
        } catch (NumberFormatException ignored) {
            page = 1;
        }
        Messages.send(sender, translator, TranslationKey.AUTH_OVERVIEW_HEADER, rows.size());
        for (AuthService.RecoveryRow row : rows.subList((page - 1) * OVERVIEW_PAGE, Math.min(rows.size(), page * OVERVIEW_PAGE))) {
            String name = server.getOfflinePlayer(row.uuid()).getName();
            Messages.send(sender, translator, TranslationKey.AUTH_OVERVIEW_ROW,
                    name != null ? name : row.uuid().toString(),
                    translator.get(row.active() ? TranslationKey.STATE_ENABLED : TranslationKey.STATE_NONE),
                    stamp(translator, row.createdAt()), stamp(translator, row.usedAt()),
                    translator.get(row.pendingReset() ? TranslationKey.STATE_ENABLED : TranslationKey.STATE_NONE));
        }
    }

    private static boolean canSee(Player player, String sub) {
        if (sub.equals("premium")) {
            return true;
        }
        if (ADMIN.contains(sub)) {
            return player.hasPermission(ADMIN_PERMISSION);
        }
        if (sub.equals("antibot")) {
            SubcommandHandler antibot = dev.zellys.nexus.antibot.AntibotModule.getCommand();
            return antibot != null && antibot.canUse(player);
        }
        return true;
    }
}
