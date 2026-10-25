/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.auth;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.command.SubcommandHandler;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

public final class AuthSubcommand implements SubcommandHandler {
    static final String PLAYER_PERMISSION = "zn.auth.player";
    static final String ADMIN_PERMISSION = "zn.auth.admin";
    static final Set<String> PRE_LOGIN = Set.of("login", "register", "captcha", "form", "menu");
    private static final Set<String> ADMIN = Set.of("delacc", "premium", "cracked", "freemium", "getlogs", "admin");
    private static final List<String> SUBCOMMANDS = Arrays.asList(
            "register", "login", "logout", "unregister", "delacc", "changepassword", "email",
            "totp", "otp", "pin", "remember", "captcha", "verification", "premium", "cracked",
            "freemium", "getlogs", "admin", "form", "menu", "antibot", "ab"
    );

    private final Supplier<Translator> translators;
    private final AuthService service;
    private final Server server;
    private final dev.zellys.nexus.dialog.DialogManager dialogs;
    private final PremiumVerifier verifier;
    private final AuthWorldManager worldManager;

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

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator translator = translators.get();
        if (!(source.getSender() instanceof Player player)) {
            return;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (dialogs != null && dialogs.useDialogs()) {
                AuthMenu.show(translator, service, server, player);
                return;
            }
            if (!service.isAuthed(player.getUniqueId(), AuthModule.address(player))) {
                boolean registered = service.hasAccount(player.getUniqueId());
                player.sendMessage(Messages.of(translator, registered ? TranslationKey.AUTH_NEED_LOGIN : TranslationKey.AUTH_NEED_REGISTER));
                return;
            }
            player.sendMessage(Messages.of(translator, TranslationKey.AUTH_USAGE));
            return;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        if (!PRE_LOGIN.contains(sub) && !service.isAuthed(player.getUniqueId(), AuthModule.address(player))) {
            boolean registered = service.hasAccount(player.getUniqueId());
            player.sendMessage(Messages.of(translator, registered ? TranslationKey.AUTH_NEED_LOGIN : TranslationKey.AUTH_NEED_REGISTER));
            return;
        }
        boolean selfPremium = sub.equals("premium") && args.length == 1;
        if (ADMIN.contains(sub) && !selfPremium && !player.hasPermission(ADMIN_PERMISSION)) {
            player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
            return;
        }
        switch (sub) {
            case "register":
                if (args.length != 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_REGISTER_USAGE));
                    return;
                }
                switch (service.register(player.getUniqueId(), AuthModule.address(player), args[1], player.getName())) {
                    case OK -> {
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_REGISTERED));
                        if (worldManager != null) {
                            worldManager.teleportBack(player);
                        }
                        dev.zellys.nexus.integration.HollowKraftBridge.sendPayload(player, "auth_status", "{\"authenticated\":true}");
                    }
                    case ALREADY_REGISTERED -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_ALREADY_REGISTERED));
                    case TOO_MANY_ACCOUNTS -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_TOO_MANY_ACCOUNTS));
                    case WEAK_PASSWORD -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_WEAK_PASSWORD));
                    case LONG_PASSWORD -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_LONG_PASSWORD, service.security().maxPasswordLength()));
                    default -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_SHORT_PASSWORD));
                }
                break;
            case "login":
                if (args.length < 2 || args.length > 4) {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_LOGIN_USAGE));
                    return;
                }
                String totp = args.length > 2 ? args[2] : null;
                String pin = args.length > 3 ? args[3] : null;
                if (args.length == 3 && !service.requiresTotp(player.getUniqueId())
                        && service.requiresPin(player.getUniqueId())) {
                    pin = args[2];
                    totp = null;
                }
                switch (service.login(player.getUniqueId(), AuthModule.address(player), args[1], totp, pin)) {
                    case OK -> {
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_LOGGED_IN));
                        if (worldManager != null) {
                            worldManager.teleportBack(player);
                        }
                        dev.zellys.nexus.integration.HollowKraftBridge.sendPayload(player, "auth_status", "{\"authenticated\":true}");
                    }
                    case NOT_REGISTERED -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_NOT_REGISTERED));
                    case LOCKED_OUT -> {
                        AuthSecurity.LockStatus lock = service.security().checkLock(player.getUniqueId(), AuthModule.address(player));
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_TOO_MANY_ATTEMPTS, lock.remainingSeconds()));
                    }
                    case TOTP_REQUIRED -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_TOTP_REQUIRED));
                    case TOTP_INVALID -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_TOTP_INVALID));
                    case PIN_REQUIRED -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PIN_REQUIRED));
                    case PIN_INVALID -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PIN_INVALID));
                    default -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_WRONG_PASSWORD));
                }
                break;
            case "logout":
                service.logout(player.getUniqueId());
                player.sendMessage(Messages.of(translator, TranslationKey.AUTH_LOGGED_OUT));
                break;
            case "unregister":
                if (args.length != 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_USAGE));
                    return;
                }
                switch (service.unregister(player.getUniqueId(), args[1])) {
                    case OK -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_UNREGISTERED));
                    case NOT_REGISTERED -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_NOT_REGISTERED));
                    default -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_WRONG_PASSWORD));
                }
                break;
            case "delacc":
                if (args.length != 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_ADMIN_USAGE));
                    return;
                }
                Player targetDel = server.getPlayer(args[1]);
                if (targetDel != null) {
                    if (service.deleteAccount(targetDel.getUniqueId()) == AuthService.AuthResult.OK) {
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_ACCOUNT_DELETED, args[1]));
                    }
                }
                break;
            case "changepassword":
                if (args.length != 3) {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_USAGE));
                    return;
                }
                switch (service.changePassword(player.getUniqueId(), args[1], args[2])) {
                    case OK -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PASSWORD_CHANGED));
                    case NOT_REGISTERED -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_NOT_REGISTERED));
                    case WRONG_PASSWORD -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PASSWORD_MISMATCH));
                    case WEAK_PASSWORD -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_WEAK_PASSWORD));
                    case LONG_PASSWORD -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_LONG_PASSWORD, service.security().maxPasswordLength()));
                    default -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_SHORT_PASSWORD));
                }
                break;
            case "email":
                if (args.length < 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_EMAIL_USAGE));
                    return;
                }
                if (args[1].equalsIgnoreCase("add") || args[1].equalsIgnoreCase("change")) {
                    if (args.length == 3) {
                        service.setEmail(player.getUniqueId(), args[2]);
                        player.sendMessage(Messages.of(translator, args[1].equalsIgnoreCase("add") ? TranslationKey.AUTH_EMAIL_ADDED : TranslationKey.AUTH_EMAIL_CHANGED));
                    } else {
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_EMAIL_USAGE));
                    }
                } else if (args[1].equalsIgnoreCase("recover")) {
                    if (service.getEmail(player.getUniqueId()) == null) {
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_NO_EMAIL));
                    } else if (args.length == 2) {
                        String code = service.issueVerification(player.getUniqueId());
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_VERIFICATION_SENT, code));
                    } else if (args.length == 4 && service.confirmVerification(player.getUniqueId(), args[2])) {
                        switch (service.resetPassword(player.getUniqueId(), args[3])) {
                            case OK -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PASSWORD_CHANGED));
                            case WEAK_PASSWORD -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_WEAK_PASSWORD));
                            case LONG_PASSWORD -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_LONG_PASSWORD, service.security().maxPasswordLength()));
                            default -> player.sendMessage(Messages.of(translator, TranslationKey.AUTH_SHORT_PASSWORD));
                        }
                    } else {
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_VERIFICATION_FAIL));
                    }
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_EMAIL_USAGE));
                }
                break;
            case "totp":
                if (args.length < 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_TOTP_USAGE));
                    return;
                }
                if (args[1].equalsIgnoreCase("setup")) {
                    String secret = service.setupTotp(player.getUniqueId());
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_TOTP_SETUP, secret));
                } else if (args[1].equalsIgnoreCase("confirm")) {
                    if (args.length == 3 && service.confirmTotp(player.getUniqueId(), args[2])) {
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_TOTP_ENABLED));
                    } else {
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_TOTP_INVALID));
                    }
                } else if (args[1].equalsIgnoreCase("disable")) {
                    service.disableTotp(player.getUniqueId());
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_TOTP_DISABLED));
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_TOTP_USAGE));
                }
                break;
            case "otp":
                if (args.length < 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_OTP_USAGE));
                    return;
                }
                if (args[1].equalsIgnoreCase("generate")) {
                    String code = service.generateOtp(player.getUniqueId());
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_OTP_GENERATED, code));
                } else if (args[1].equalsIgnoreCase("verify")) {
                    if (args.length == 3 && service.verifyOtp(player.getUniqueId(), args[2])) {
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_OTP_VERIFIED));
                    } else {
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_OTP_INVALID));
                    }
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_OTP_USAGE));
                }
                break;
            case "pin":
                if (args.length < 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PIN_USAGE));
                    return;
                }
                if (args[1].equalsIgnoreCase("set")) {
                    if (args.length == 3) {
                        service.setPin(player.getUniqueId(), args[2]);
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PIN_SET));
                    } else {
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PIN_USAGE));
                    }
                } else if (args[1].equalsIgnoreCase("verify")) {
                    if (args.length == 3 && service.verifyPin(player.getUniqueId(), args[2])) {
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PIN_VERIFIED));
                    } else {
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PIN_INVALID));
                    }
                } else if (args[1].equalsIgnoreCase("reset")) {
                    service.resetPin(player.getUniqueId());
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PIN_RESET));
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PIN_USAGE));
                }
                break;
            case "remember":
                if (args.length == 2) {
                    boolean on = args[1].equalsIgnoreCase("on");
                    service.setRemember(player.getUniqueId(), on);
                    player.sendMessage(Messages.of(translator, on ? TranslationKey.AUTH_REMEMBER_ON : TranslationKey.AUTH_REMEMBER_OFF));
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_USAGE));
                }
                break;
            case "captcha":
                if (args.length == 1) {
                    String challenge = service.issueCaptcha(player.getUniqueId());
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_CAPTCHA_CHALLENGE, challenge));
                } else if (args.length == 2 && service.answerCaptcha(player.getUniqueId(), args[1])) {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_CAPTCHA_OK));
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_CAPTCHA_FAIL));
                }
                break;
            case "verification":
                if (args.length == 1) {
                    String code = service.issueVerification(player.getUniqueId());
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_VERIFICATION_SENT, code));
                } else if (args.length == 2 && service.confirmVerification(player.getUniqueId(), args[1])) {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_VERIFICATION_OK));
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_VERIFICATION_FAIL));
                }
                break;
            case "premium":
                if (args.length == 1) {
                    if (!verifier.verificationPathActive(server.getOnlineMode())) {
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PREMIUM_UNAVAILABLE));
                        return;
                    }
                    if (!verifier.verify(player.getUniqueId(), player.getName(), server.getOnlineMode()).verified()) {
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PREMIUM_NOT_VERIFIED));
                        return;
                    }
                    service.setPremium(player.getUniqueId(), player.getName());
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PREMIUM_SELF_SET));
                } else if (args.length == 2) {
                    Player target = server.getPlayer(args[1]);
                    if (target != null) {
                        service.setPremium(target.getUniqueId(), player.getName());
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_PREMIUM_SET, args[1]));
                    }
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_USAGE));
                }
                break;
            case "cracked":
                if (args.length == 2) {
                    Player target = server.getPlayer(args[1]);
                    if (target != null) {
                        service.setCracked(target.getUniqueId(), player.getName());
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_CRACKED_SET, args[1]));
                    }
                }
                break;
            case "freemium":
                if (args.length == 2) {
                    Player target = server.getPlayer(args[1]);
                    if (target != null) {
                        service.setFreemium(target.getUniqueId(), player.getName());
                        player.sendMessage(Messages.of(translator, TranslationKey.AUTH_FREEMIUM_SET, args[1]));
                    }
                }
                break;
            case "getlogs":
                if (args.length == 2) {
                    Player target = server.getPlayer(args[1]);
                    if (target != null) {
                        List<String> logs = service.getLogs(target.getUniqueId());
                        if (logs.isEmpty()) {
                            player.sendMessage(Messages.of(translator, TranslationKey.AUTH_LOGS_EMPTY));
                        } else {
                            player.sendMessage(Messages.of(translator, TranslationKey.AUTH_LOGS_HEADER, args[1]));
                            for (String log : logs) {
                                player.sendMessage(Messages.of(translator, TranslationKey.AUTH_LOGS_ENTRY, log));
                            }
                        }
                    }
                }
                break;
            case "admin":
                if (args.length < 2) {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_ADMIN_USAGE));
                    return;
                }
                if (args[1].equalsIgnoreCase("reload")) {
                    service.reload();
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_ADMIN_RELOADED));
                } else if (args[1].equalsIgnoreCase("purge")) {
                    int days = args.length == 3 ? Integer.parseInt(args[2]) : 30;
                    int count = service.purgeInactive(days);
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_ADMIN_PURGED, count));
                } else if (args[1].equalsIgnoreCase("forcelogin")) {
                    if (args.length == 3) {
                        Player target = server.getPlayer(args[2]);
                        if (target != null) {
                            service.forceLogin(target.getUniqueId(), AuthModule.address(target));
                            player.sendMessage(Messages.of(translator, TranslationKey.AUTH_ADMIN_FORCELOGIN, args[2]));
                        }
                    }
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_ADMIN_USAGE));
                }
                break;
            case "antibot", "ab":
                SubcommandHandler antibot = dev.zellys.nexus.antibot.AntibotModule.getCommand();
                if (antibot == null) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CMD_UNKNOWN_SUB, sub));
                    return;
                }
                if (!antibot.canUse(player)) {
                    player.sendMessage(Messages.of(translator, TranslationKey.CMD_NO_PERMISSION));
                    return;
                }
                antibot.execute(source, Arrays.copyOfRange(args, 1, args.length));
                break;
            case "form":
                if (dialogs != null && dialogs.useDialogs()) {
                    AuthForm.show(translator, service, player);
                } else {
                    player.sendMessage(Messages.of(translator, TranslationKey.AUTH_USAGE));
                }
                break;
            default:
                player.sendMessage(Messages.of(translator, TranslationKey.AUTH_USAGE));
                break;
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (!(source.getSender() instanceof Player player)) {
            return List.of();
        }
        boolean authed = service.isAuthed(player.getUniqueId(), AuthModule.address(player));
        if (args.length <= 1) {
            List<String> visible = new ArrayList<>();
            for (String sub : SUBCOMMANDS) {
                if (authed ? canSee(player, sub) : PRE_LOGIN.contains(sub)) {
                    visible.add(sub);
                }
            }
            return SubcommandHandler.matching(visible, args.length == 0 ? new String[] {""} : args, 0);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (!authed || !canSee(player, sub)) {
            return List.of();
        }
        return switch (sub) {
            case "email" -> SubcommandHandler.matching(List.of("add", "change", "recover"), args, 1);
            case "totp" -> SubcommandHandler.matching(List.of("setup", "confirm", "disable"), args, 1);
            case "otp" -> SubcommandHandler.matching(List.of("generate", "verify"), args, 1);
            case "pin" -> SubcommandHandler.matching(List.of("set", "verify", "reset"), args, 1);
            case "remember" -> SubcommandHandler.matching(List.of("on", "off"), args, 1);
            case "login" -> List.of();
            case "premium" -> args.length == 2 && player.hasPermission(ADMIN_PERMISSION)
                    ? SubcommandHandler.players(args, 1)
                    : List.of();
            case "form", "menu" -> SubcommandHandler.matching(List.of("dialog", "inventory", "auto"), args, 1);
            case "unregister" -> player.hasPermission(ADMIN_PERMISSION) ? SubcommandHandler.players(args, 1) : List.of();
            case "delacc", "cracked", "freemium", "getlogs" -> SubcommandHandler.players(args, 1);
            case "admin" -> args.length == 3 && args[1].equalsIgnoreCase("forcelogin")
                    ? SubcommandHandler.players(args, 2)
                    : SubcommandHandler.matching(List.of("reload", "purge", "forcelogin"), args, 1);
            case "antibot", "ab" -> {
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
        return false;
    }

    @Override
    public boolean openBeforeLogin() {
        return true;
    }

    private static boolean canSee(Player player, String sub) {
        if (sub.equals("premium")) {
            return true;
        }
        if (ADMIN.contains(sub)) {
            return player.hasPermission(ADMIN_PERMISSION);
        }
        if (sub.equals("antibot") || sub.equals("ab")) {
            SubcommandHandler antibot = dev.zellys.nexus.antibot.AntibotModule.getCommand();
            return antibot != null && antibot.canUse(player);
        }
        return true;
    }
}
