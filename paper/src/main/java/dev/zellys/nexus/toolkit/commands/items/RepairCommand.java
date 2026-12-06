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
import org.bukkit.inventory.meta.Damageable;

public final class RepairCommand extends ToolkitCommand {

    public RepairCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "repair", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        domain.runOnOwner(player, () -> {
            ItemStack item = player.getInventory().getItemInMainHand();
            if (item.getType() == Material.AIR || !(item.getItemMeta() instanceof Damageable dmg)) {
                domain.send(player, TranslationKey.TOOLKIT_REPAIR_NOTHING);
                return;
            }
            int cost = domain.plugin() != null && domain.plugin().config() != null && domain.plugin().config().itemedit() != null
                    ? domain.plugin().config().itemedit().repairCost() : 0;
            if (cost > 0 && !player.hasPermission("zn.admin")) {
                if (player.getLevel() < cost) {
                    domain.send(player, TranslationKey.CMD_NO_PERMISSION);
                    return;
                }
                player.setLevel(Math.max(0, player.getLevel() - cost));
            }
            dmg.setDamage(0);
            item.setItemMeta(dmg);
            domain.send(player, TranslationKey.TOOLKIT_REPAIRED);
        });
    }

    @Override
    public java.util.Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length <= 1) {
            return domain.startingWith(java.util.List.of("all", "hand"), args, 0);
        }
        return java.util.List.of();
    }
}
