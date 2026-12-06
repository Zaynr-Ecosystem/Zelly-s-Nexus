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
package dev.zellys.nexus.toolkit.commands.moderation;

import dev.zellys.nexus.ban.BanService;
import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Arrays;
import java.util.Collection;

public final class BanCommand extends ModerationCommand {

    public BanCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "ban");
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        if (args.length < 1
                || (args.length == 1 && (args[0].equalsIgnoreCase("menu") || args[0].equalsIgnoreCase("gui")))) {
            BanService service = banService(source);
            if (service == null) {
                return;
            }
            if (domain.plugin() != null && source.getSender() instanceof org.bukkit.entity.Player player) {
                dev.zellys.nexus.ban.BanDialog.show(domain.plugin(), player, dev.zellys.nexus.dialog.DialogOrigin.NONE);
                return;
            }
            domain.send(source.getSender(), TranslationKey.TOOLKIT_USAGE_TARGET, "ban <player|ip|list|menu> [duration] [reason] [--ip]");
            return;
        }
        BanService service = banService(source);
        if (service == null) {
            return;
        }
        String target = args[0];
        if (target.equalsIgnoreCase("list")) {
            service.listBans(source.getSender());
            return;
        }
        // Merged ban: /zn ban <player|ip> [duration] [reason] [--ip]; duration like 30m, 2h, 7d (omitted = permanent).
        java.util.List<String> rest = new java.util.ArrayList<>(Arrays.asList(args).subList(1, args.length));
        boolean ip = rest.removeIf(a -> a.equalsIgnoreCase("--ip")) || target.matches("[0-9a-fA-F.:]+") && target.matches(".*[.:].*");
        java.time.Duration duration = null;
        String durationLabel = null;
        if (!rest.isEmpty() && dev.zellys.nexus.ban.BanDurations.matches(rest.get(0))
                && !dev.zellys.nexus.ban.BanDurations.isPermanent(rest.get(0))) {
            durationLabel = rest.remove(0);
            duration = dev.zellys.nexus.ban.BanDurations.parse(durationLabel);
        } else if (!rest.isEmpty() && dev.zellys.nexus.ban.BanDurations.isPermanent(rest.get(0))) {
            rest.remove(0);
        }
        String reason = rest.isEmpty()
                ? domain.translator().get(duration != null ? TranslationKey.TOOLKIT_DEFAULT_TEMPBAN_REASON : TranslationKey.TOOLKIT_DEFAULT_BAN_REASON)
                : String.join(" ", rest);
        if (duration != null) {
            if (ip) {
                service.tempbanIp(target, duration, durationLabel, reason, source.getSender());
            } else {
                service.tempban(target, duration, durationLabel, reason, source.getSender());
            }
        } else if (ip) {
            service.banIp(target, reason, source.getSender());
        } else {
            service.ban(target, reason, source.getSender());
        }
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            java.util.List<String> list = new java.util.ArrayList<>(domain.playerNames(args, 0));
            String prefix = args != null && args.length == 1 ? args[0].toLowerCase(java.util.Locale.ROOT) : "";
            if ("list".startsWith(prefix) && !list.contains("list")) {
                list.add("list");
            }
            if ("menu".startsWith(prefix) && !list.contains("menu")) {
                list.add("menu");
            }
            return list;
        }
        return java.util.List.of();
    }
}
