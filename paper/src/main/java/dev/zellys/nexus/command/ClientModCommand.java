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
package dev.zellys.nexus.command;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.api.ClientModEnvironment;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.integration.ClientModBridge;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;

public final class ClientModCommand implements SubcommandHandler {

    public static final String PERMISSION = "zn.clientmod.admin";
    private static final List<String> ACTIONS = List.of("status");

    private final ZellysNexus plugin;

    public ClientModCommand(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        Translator translator = plugin.translator();
        if (args.length == 0) {
            Messages.send(sender, translator, TranslationKey.CLIENTMOD_USAGE);
            return;
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "status" -> {
                ClientModEnvironment env = ClientModBridge.currentEnvironment(plugin);
                boolean active = env.isClientModActive();
                String state = translator.get(active ? TranslationKey.STATE_ENABLED : TranslationKey.STATE_DISABLED);
                String features = active && plugin.isModuleEnabled("toolkit")
                        ? translator.get(TranslationKey.CLIENTMOD_FEATURES_PRANKS)
                        : translator.get(TranslationKey.CLIENTMOD_FEATURES_NONE);
                Messages.send(sender, translator, TranslationKey.CLIENTMOD_STATUS, state, env.profileId(), features);
            }
            default -> Messages.send(sender, translator, TranslationKey.CLIENTMOD_USAGE);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return SubcommandHandler.matching(ACTIONS, args, 0);
        }
        return List.of();
    }

    @Override
    public String permission() {
        return PERMISSION;
    }

    @Override
    public boolean canUse(CommandSender sender) {
        if (sender == null) {
            return false;
        }
        if (sender instanceof ConsoleCommandSender) {
            return true;
        }
        return sender.hasPermission(PERMISSION) || sender.hasPermission("zn.admin");
    }

    @Override
    public boolean allowConsole() {
        return true;
    }
}
