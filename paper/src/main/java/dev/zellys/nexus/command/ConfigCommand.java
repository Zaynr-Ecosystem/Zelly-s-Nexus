/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 */
package dev.zellys.nexus.command;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.config.NexusConfig;
import dev.zellys.nexus.dialog.ConfigEditorDialog;
import dev.zellys.nexus.dialog.DialogOrigin;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.bukkit.entity.Player;

public final class ConfigCommand implements SubcommandHandler {
    private final ZellysNexus plugin;

    public ConfigCommand(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        if (!(source.getSender() instanceof Player player)) {
            source.getSender().sendMessage(Messages.of(plugin.translator(), TranslationKey.CMD_PLAYER_ONLY));
            return;
        }
        if (args.length > 0) {
            ConfigEditorDialog.showModule(plugin, player, args[0].toLowerCase(), DialogOrigin.NONE);
        } else {
            ConfigEditorDialog.show(plugin, player, DialogOrigin.NONE);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            List<String> list = new ArrayList<>();
            list.add("core");
            list.addAll(NexusConfig.MODULE_IDS);
            String lower = args.length == 1 ? args[0].toLowerCase() : "";
            return list.stream().filter(s -> s.startsWith(lower)).sorted().toList();
        }
        return List.of();
    }

    @Override
    public String permission() {
        return "zn.admin";
    }

    @Override
    public boolean allowConsole() {
        return false;
    }
}
