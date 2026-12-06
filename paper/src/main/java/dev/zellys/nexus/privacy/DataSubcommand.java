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
package dev.zellys.nexus.privacy;

import dev.zellys.nexus.ZellysNexus;
import dev.zellys.nexus.auth.AdminAccess;
import dev.zellys.nexus.auth.AuthDataSubcommand;
import dev.zellys.nexus.command.SubcommandHandler;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.common.translation.Translator;
import dev.zellys.nexus.dialog.PrivacyDialog;
import dev.zellys.nexus.text.Messages;
import dev.zellys.nexus.network.NetworkReport;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** {@code /zn data}: delete one player's data, purge old IPs and manage the admin access code. */
public final class DataSubcommand implements SubcommandHandler {
    public static final String PERMISSION = "zn.data.admin";

    private final ZellysNexus plugin;

    public DataSubcommand(ZellysNexus plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        Translator t = plugin.translator();
        CommandSender sender = source.getSender();
        switch (args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT)) {
            case "delete" -> {
                if (args.length != 3) {
                    Messages.send(sender, t, TranslationKey.DATA_USAGE);
                    return;
                }
                AdminAccess.Result result = plugin.adminAccess().verify(sender.getName(), args[2]);
                if (result != AdminAccess.Result.GRANTED) {
                    plugin.accessAudit().record(sender.getName(), "data-delete", args[1], result.name());
                    Messages.send(sender, t, result == AdminAccess.Result.LOCKED ? TranslationKey.AUTHDATA_LOCKED
                            : result == AdminAccess.Result.NOT_SET ? TranslationKey.DATA_NOT_SET : TranslationKey.AUTHDATA_DENIED);
                    return;
                }
                PlayerEraser.erase(plugin, sender, args[1]);
            }
            case "network" -> NetworkReport.send(plugin, sender);
            case "purge" -> {
                Retention.Counts counts = Retention.purge(plugin);
                if (counts.total() == 0) {
                    Messages.send(sender, t, TranslationKey.DATA_PURGE_KEPT);
                } else {
                    Messages.send(sender, t, TranslationKey.DATA_PURGED, counts.ips(), counts.loginHistory(),
                            counts.banHistory(), counts.auditFiles(), counts.logFiles());
                }
            }
            case "purgeips" -> {
                int removed = IpRetention.purge(plugin);
                if (removed < 0) {
                    Messages.send(sender, t, TranslationKey.DATA_IPS_KEPT);
                } else {
                    Messages.send(sender, t, TranslationKey.DATA_IPS_PURGED, removed, IpRetention.days(plugin));
                }
            }
            // The code is shared with /zn authdata, which only exists while the auth module is on.
            case "setcode", "changecode" -> new AuthDataSubcommand(plugin::translator, null, plugin::adminAccess,
                    plugin.accessAudit(), plugin.getServer()).execute(source, args);
            case "" -> {
                if (sender instanceof Player player && plugin.dialogs().useDialogs()) {
                    PrivacyDialog.show(plugin, player);
                } else {
                    Messages.send(sender, t, TranslationKey.DATA_USAGE);
                }
            }
            default -> Messages.send(sender, t, TranslationKey.DATA_USAGE);
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return SubcommandHandler.matching(List.of("delete", "purge", "purgeips", "network", "setcode", "changecode"),
                    args.length == 0 ? new String[] {""} : args, 0);
        }
        return args[0].equalsIgnoreCase("delete") && args.length == 2 ? SubcommandHandler.players(args, 1) : List.of();
    }

    @Override
    public String permission() {
        return PERMISSION;
    }
}
