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
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class PowerToolCommand extends ToolkitCommand {

    public PowerToolCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "powertool", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_POWERTOOL);
            return;
        }
        if (args[0].equalsIgnoreCase("list")) {
            java.util.Map<Material, String> tools = data.getPowerTools(player.getUniqueId());
            domain.send(player, tools.isEmpty() ? TranslationKey.TOOLKIT_POWERTOOL_NONE : TranslationKey.TOOLKIT_POWERTOOL_LIST,
                    tools.isEmpty() ? new Object[0] : new Object[] {tools.toString()});
            return;
        }
        if (args[0].equalsIgnoreCase("toggle")) {
            boolean state = data.togglePowerTools(player.getUniqueId());
            domain.send(player, state ? TranslationKey.TOOLKIT_POWERTOOL_ON : TranslationKey.TOOLKIT_POWERTOOL_OFF);
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType() == Material.AIR) {
            domain.send(player, TranslationKey.TOOLKIT_REPAIR_NOTHING);
            return;
        }
        String cmd = String.join(" ", args);
        if (cmd.equalsIgnoreCase("c") || cmd.equalsIgnoreCase("clear")) {
            data.clearPowerTool(player.getUniqueId(), item.getType());
            domain.send(player, TranslationKey.TOOLKIT_POWERTOOL_CLEARED);
            return;
        }
        data.setPowerTool(player.getUniqueId(), item.getType(), cmd);
        domain.send(player, TranslationKey.TOOLKIT_POWERTOOL_SET, cmd);
    }

    @Override
    public java.util.Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return domain.startingWith(java.util.List.of("clear", "list", "toggle"), args, 0);
        }
        return java.util.List.of();
    }
}
