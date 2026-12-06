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

import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;

public final class AuthDataSubcommand implements SubcommandHandler {
    public static final String PERMISSION = "zn.auth.admin";

    private final Supplier<Translator> translators;
    private final AuthService service;
    private final Supplier<AdminAccess> access;
    private final AccessAudit audit;
    private final Server server;

    public AuthDataSubcommand(Supplier<Translator> translators, AuthService service, Supplier<AdminAccess> access, AccessAudit audit, Server server) {
        this.translators = translators;
        this.service = service;
        this.access = access;
        this.audit = audit;
        this.server = server;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator t = translators.get();
        CommandSender sender = source.getSender();
        String actor = sender.getName();
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "setcode" -> {
                if (args.length != 2) {
                    Messages.send(sender, t, TranslationKey.AUTHDATA_USAGE);
                    return;
                }
                AdminAccess.Result result = access.get().setCode(args[1]);
                audit.record(actor, "setcode", "-", result.name());
                Messages.send(sender, t, switch (result) {
                    case GRANTED -> TranslationKey.AUTHDATA_CODE_SET;
                    case TOO_SHORT -> TranslationKey.AUTHDATA_CODE_TOO_SHORT;
                    default -> TranslationKey.AUTHDATA_CODE_ALREADY_SET;
                });
            }
            case "changecode" -> {
                if (args.length != 3) {
                    Messages.send(sender, t, TranslationKey.AUTHDATA_USAGE);
                    return;
                }
                AdminAccess.Result result = access.get().changeCode(actor, args[1], args[2]);
                audit.record(actor, "changecode", "-", result.name());
                Messages.send(sender, t, switch (result) {
                    case GRANTED -> TranslationKey.AUTHDATA_CODE_CHANGED;
                    case TOO_SHORT -> TranslationKey.AUTHDATA_CODE_TOO_SHORT;
                    case LOCKED -> TranslationKey.AUTHDATA_LOCKED;
                    case NOT_SET -> TranslationKey.AUTHDATA_NOT_SET;
                    default -> TranslationKey.AUTHDATA_DENIED;
                });
            }
            case "view" -> view(sender, t, args);
            default -> Messages.send(sender, t, TranslationKey.AUTHDATA_USAGE);
        }
    }

    private void view(CommandSender sender, Translator t, String[] args) {
        if (args.length != 3) {
            Messages.send(sender, t, TranslationKey.AUTHDATA_USAGE);
            return;
        }
        String actor = sender.getName();
        AdminAccess.Result result = access.get().verify(actor, args[2]);
        if (result != AdminAccess.Result.GRANTED) {
            audit.record(actor, "view", args[1], result.name());
            Messages.send(sender, t, result == AdminAccess.Result.LOCKED ? TranslationKey.AUTHDATA_LOCKED
                    : result == AdminAccess.Result.NOT_SET ? TranslationKey.AUTHDATA_NOT_SET : TranslationKey.AUTHDATA_DENIED);
            return;
        }
        UUID uuid = server.getOfflinePlayer(args[1]).getUniqueId();
        if (!service.hasAccount(uuid)) {
            audit.record(actor, "view", args[1], "NO_ACCOUNT");
            Messages.send(sender, t, TranslationKey.AUTHDATA_NO_ACCOUNT, args[1]);
            return;
        }
        audit.record(actor, "view", args[1], "GRANTED");
        Messages.send(sender, t, TranslationKey.AUTHDATA_VIEW_HEADER, args[1]);
        for (Map.Entry<String, String> field : service.sensitiveFields(uuid).entrySet()) {
            Messages.send(sender, t, TranslationKey.AUTHDATA_VIEW_FIELD, field.getKey(), field.getValue());
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return SubcommandHandler.matching(List.of("setcode", "changecode", "view"), args.length == 0 ? new String[] {""} : args, 0);
        }
        return args[0].equalsIgnoreCase("view") && args.length == 2 ? SubcommandHandler.players(args, 1) : List.of();
    }

    @Override
    public String permission() {
        return PERMISSION;
    }
}
