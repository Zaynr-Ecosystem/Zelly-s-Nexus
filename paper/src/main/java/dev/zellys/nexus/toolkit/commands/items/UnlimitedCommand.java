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

public final class UnlimitedCommand extends ToolkitCommand {

    public UnlimitedCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "unlimited", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType() == Material.AIR) {
            domain.send(player, TranslationKey.TOOLKIT_REPAIR_NOTHING);
            return;
        }
        boolean active = data.toggleUnlimited(player.getUniqueId(), item.getType());
        domain.send(player, active ? TranslationKey.TOOLKIT_UNLIMITED_ON : TranslationKey.TOOLKIT_UNLIMITED_OFF, item.getType().name());
    }
}
