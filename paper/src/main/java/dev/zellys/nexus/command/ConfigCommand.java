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
        if (args.length > 0 && args[0].equalsIgnoreCase("search")) {
            search(source.getSender(), String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)).trim());
            return;
        }
        if (args.length > 0 && ConfigCli.VERBS.contains(args[0].toLowerCase(java.util.Locale.ROOT))
                || !(source.getSender() instanceof Player)) {
            ConfigCli.run(plugin, source.getSender(), args);
            return;
        }
        Player player = (Player) source.getSender();
        if (args.length > 0) {
            String module = args[0].toLowerCase(java.util.Locale.ROOT);
            if (!module.equals("core") && !dev.zellys.nexus.config.NexusConfig.MODULE_IDS.contains(module)) {
                Messages.send(player, plugin.translator(), TranslationKey.CONFIG_CLI_UNKNOWN_MODULE, args[0]);
                return;
            }
            ConfigEditorDialog.showModule(plugin, player, module, DialogOrigin.NONE);
        } else {
            ConfigEditorDialog.show(plugin, player, DialogOrigin.NONE);
        }
    }

    private void search(org.bukkit.command.CommandSender sender, String query) {
        if (query.isEmpty()) {
            Messages.send(sender, plugin.translator(), TranslationKey.DIALOG_SEARCH_USAGE);
            return;
        }
        if (sender instanceof Player player && plugin.dialogs().useDialogs()) {
            ConfigEditorDialog.showSearch(plugin, player, query, 0, DialogOrigin.NONE);
            return;
        }
        var found = ConfigEditorDialog.searchValues(plugin, query);
        if (found.isEmpty()) {
            Messages.send(sender, plugin.translator(), TranslationKey.DIALOG_SEARCH_EMPTY);
            return;
        }
        Messages.send(sender, plugin.translator(), TranslationKey.DIALOG_SEARCH_COUNT, found.size(), query);
        for (var entry : found) {
            Messages.send(sender, plugin.translator(), TranslationKey.DIALOG_SEARCH_CONSOLE, entry.getKey(), entry.getValue());
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (plugin != null && args.length == 2 && args[0].equalsIgnoreCase("search")) {
            String typed = args[1].toLowerCase(java.util.Locale.ROOT);
            return ConfigEditorDialog.options(plugin, new java.util.HashMap<>()).stream()
                    .map(option -> option.key())
                    .filter(key -> key.toLowerCase(java.util.Locale.ROOT).contains(typed))
                    .distinct().sorted().toList();
        }
        if (args.length <= 1) {
            List<String> list = new ArrayList<>();
            list.add("core");
            list.add("search");
            list.addAll(ConfigCli.VERBS);
            list.addAll(NexusConfig.MODULE_IDS);
            String lower = args.length == 1 ? args[0].toLowerCase() : "";
            return list.stream().filter(s -> s.startsWith(lower)).sorted().toList();
        }
        String verb = args[0].toLowerCase(java.util.Locale.ROOT);
        if (args.length == 2 && ConfigCli.VERBS.contains(verb) && !verb.equals("modules")) {
            String typed = args[1].toLowerCase(java.util.Locale.ROOT);
            return NexusConfig.MODULE_IDS.stream().filter(s -> s.startsWith(typed)).sorted().toList();
        }
        if (plugin != null && args.length == 3 && (verb.equals("get") || verb.equals("set"))) {
            String module = args[1].toLowerCase(java.util.Locale.ROOT);
            if (!module.equals("core") && !NexusConfig.MODULE_IDS.contains(module)) {
                return List.of();
            }
            return ConfigEditorDialog.editableKeys(ConfigEditorDialog.load(plugin, module)).stream()
                    .filter(s -> s.startsWith(args[2])).sorted().toList();
        }
        return List.of();
    }

    @Override
    public String permission() {
        return "zn.admin";
    }

    @Override
    public boolean allowConsole() {
        return true;
    }
}
