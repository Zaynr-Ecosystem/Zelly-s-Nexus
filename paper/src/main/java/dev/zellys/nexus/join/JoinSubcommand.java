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
package dev.zellys.nexus.join;

import dev.zellys.nexus.text.Messages;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.dialog.JoinMenuDialog;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.entity.Player;

public final class JoinSubcommand implements SubcommandHandler {
    private final ZellysNexus plugin;
    private final JoinService service;

    public JoinSubcommand(ZellysNexus plugin, JoinService service) {
        this.plugin = plugin;
        this.service = service;
    }

    @Override
    public String permission() {
        return "zn.admin";
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator translator = plugin.translator();
        if (!(source.getSender() instanceof Player player)) {
            Messages.send(source.getSender(), translator, TranslationKey.MENU_JOIN_UNIQUE, service != null ? service.stats().count() : 0);
            return;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            JoinMenuDialog.show(plugin, player, DialogOrigin.ROOT_MENU);
            return;
        }
        if (args[0].equalsIgnoreCase("stats") || args[0].equalsIgnoreCase("unique")) {
            Messages.send(player, translator, TranslationKey.MENU_JOIN_UNIQUE, service.stats().count());
            return;
        }
        if (args[0].equalsIgnoreCase("test")) {
            service.handleJoin(player);
            return;
        }
        Messages.send(player, translator, TranslationKey.CMD_USAGE, "/zn join [menu|stats|test]");
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return SubcommandHandler.matching(List.of("menu", "stats", "unique", "test"), args.length == 0 ? new String[] {""} : args, 0);
        }
        return List.of();
    }
}
