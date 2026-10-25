/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.join;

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
            source.getSender().sendMessage("Unique joins: " + (service != null ? service.stats().count() : 0));
            return;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            JoinMenuDialog.show(plugin, player, DialogOrigin.ROOT_MENU);
            return;
        }
        if (args[0].equalsIgnoreCase("stats") || args[0].equalsIgnoreCase("unique")) {
            player.sendMessage(translator.get(TranslationKey.MENU_JOIN_UNIQUE, service.stats().count()));
            return;
        }
        if (args[0].equalsIgnoreCase("test")) {
            service.handleJoin(player);
            return;
        }
        player.sendMessage(translator.get(TranslationKey.CMD_USAGE, "/zn join [menu|stats|test]"));
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return List.of("menu", "stats", "test");
        }
        return List.of();
    }
}
