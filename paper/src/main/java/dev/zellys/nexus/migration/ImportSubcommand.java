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
package dev.zellys.nexus.migration;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.text.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.io.File;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.permissions.PermissionDefault;

public final class ImportSubcommand implements SubcommandHandler {
    static final String PERMISSION = "zn.admin.import";
    private final ZellysNexus plugin;

    private ImportSubcommand(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    public static void register(ZellysNexus plugin) {
        if (plugin.znCommand() == null) {
            return;
        }
        plugin.permission(PERMISSION, PermissionDefault.OP);
        plugin.znCommand().registerHandler("import", null, new ImportSubcommand(plugin));
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (!sender.hasPermission(PERMISSION)) {
            Messages.send(sender, plugin.translator(), TranslationKey.CMD_NO_PERMISSION);
            return;
        }
        if (args.length != 1 || !"essentials".equalsIgnoreCase(args[0])) {
            Messages.send(sender, plugin.translator(), TranslationKey.IMPORT_USAGE);
            return;
        }
        File folder = new File(plugin.getDataFolder().getParentFile(), "Essentials");
        EssentialsImporter.Result result = EssentialsImporter.read(folder, this::worldName);
        if (result.homes().isEmpty() && result.warps().isEmpty()) {
            Messages.send(sender, plugin.translator(), TranslationKey.IMPORT_NOT_FOUND, folder.getPath());
            return;
        }
        int homes = 0;
        if (plugin.homes() != null) {
            for (var entry : result.homes().entrySet()) {
                homes += plugin.homes().importHomes(entry.getKey(), entry.getValue());
            }
        }
        int warps = plugin.warps() == null ? 0 : plugin.warps().importWarps(result.warps());
        Messages.send(sender, plugin.translator(), TranslationKey.IMPORT_DONE, homes, result.homes().size(), warps);
    }

    private String worldName(String idOrName) {
        try {
            World world = plugin.getServer().getWorld(UUID.fromString(idOrName));
            return world == null ? null : world.getName();
        } catch (IllegalArgumentException notAUuid) {
            return idOrName;
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return args.length <= 1 ? List.of("essentials") : List.of();
    }

    @Override
    public String permission() {
        return PERMISSION;
    }

    @Override
    public boolean allowConsole() {
        return true;
    }
}
