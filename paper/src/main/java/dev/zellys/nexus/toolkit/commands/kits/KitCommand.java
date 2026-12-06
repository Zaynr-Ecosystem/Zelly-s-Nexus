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
package dev.zellys.nexus.toolkit.commands.kits;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.kits.KitService;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class KitCommand extends KitSubcommand {

    public KitCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "kit", true);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length < 1) {
            domain.send(sender, TranslationKey.TOOLKIT_KIT_LIST, String.join(", ", data.kits.keySet()));
            return;
        }
        ToolkitData.Kit kit = data.kits.get(args[0].toLowerCase());
        if (kit == null) {
            domain.send(sender, TranslationKey.TOOLKIT_KIT_NOT_FOUND, args[0]);
            return;
        }
        Player target = domain.targetOrSelf(source, args, 1);
        if (target == null) {
            return;
        }
        boolean bypass = sender.hasPermission("zn.kit.admin") || sender.hasPermission("zn.admin");
        KitService.claim(domain.plugin(), domain.translator(), data, sender, target, kit, bypass);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return args.length <= 1
                ? domain.startingWith(List.copyOf(data.kits.keySet()), args, 0)
                : domain.playerNames(args, 1);
    }
}
