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
package dev.zellys.nexus.toolkit.commands.teleport;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import org.bukkit.entity.Player;

public final class TpahereCommand extends ToolkitCommand {

    public TpahereCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "tpahere", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_TARGET, "tpahere <player>");
            return;
        }
        Player target = domain.findAuthedPlayer(player, args[0]);
        if (target == null) {
            return;
        }
        if (!data.tpToggles.getOrDefault(target.getUniqueId(), true)) {
            domain.send(player, TranslationKey.TOOLKIT_TP_DISABLED, target.getName());
            return;
        }
        if (domain.refusedByIgnore(player, target.getUniqueId(), target.getName())) {
            return;
        }
        data.tpaRequests.put(target.getUniqueId(), new ToolkitData.TpaRequest(player.getUniqueId(), target.getUniqueId(), true, System.currentTimeMillis()));
        domain.send(player, TranslationKey.TOOLKIT_REQUEST_SENT, target.getName());
        if (data.tpAuto.contains(target.getUniqueId())) {
            domain.send(target, TranslationKey.TOOLKIT_REQUEST_AUTO, player.getName());
            domain.runOnOwner(target, () -> TpacceptCommand.accept(domain, data, target));
            return;
        }
        domain.send(target, TranslationKey.TOOLKIT_REQUEST_HERE, player.getName());
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return domain.playerNames(args, 0);
    }
}
