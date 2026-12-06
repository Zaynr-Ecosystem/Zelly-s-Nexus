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
package dev.zellys.nexus.toolkit.commands.items;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.inventory.MenuType;

/** One command for the crafting stations that used to have a verb each: /zn toolkit table &lt;type&gt;. */
public final class TableCommand extends ToolkitCommand {

    private static final List<String> TYPES = List.of("grindstone", "smithing", "loom", "stonecutter", "cartography");

    public TableCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "table", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        String type = args.length > 0 ? args[0].toLowerCase(java.util.Locale.ROOT) : "";
        if (!TYPES.contains(type)) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_TARGET, "table <" + String.join("|", TYPES) + ">");
            return;
        }
        domain.runOnOwner(player, () -> {
            switch (type) {
                case "grindstone" -> VirtualMenus.open(player, MenuType.GRINDSTONE);
                case "smithing" -> VirtualMenus.open(player, MenuType.SMITHING);
                case "loom" -> VirtualMenus.open(player, MenuType.LOOM);
                case "stonecutter" -> VirtualMenus.open(player, MenuType.STONECUTTER);
                default -> VirtualMenus.open(player, MenuType.CARTOGRAPHY_TABLE);
            }
        });
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return args.length <= 1 ? domain.startingWith(TYPES, args, 0) : List.of();
    }
}
