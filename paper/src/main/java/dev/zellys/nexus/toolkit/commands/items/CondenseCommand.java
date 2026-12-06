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
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public final class CondenseCommand extends ToolkitCommand {

    private static final Map<Material, Material> RECIPES = Map.of(
            Material.IRON_INGOT, Material.IRON_BLOCK,
            Material.GOLD_INGOT, Material.GOLD_BLOCK,
            Material.DIAMOND, Material.DIAMOND_BLOCK,
            Material.EMERALD, Material.EMERALD_BLOCK,
            Material.COPPER_INGOT, Material.COPPER_BLOCK,
            Material.REDSTONE, Material.REDSTONE_BLOCK,
            Material.LAPIS_LAZULI, Material.LAPIS_BLOCK,
            Material.COAL, Material.COAL_BLOCK
    );

    public CondenseCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "condense", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        domain.runOnOwner(player, () -> {
            PlayerInventory inv = player.getInventory();
            boolean changed = false;
            for (Map.Entry<Material, Material> entry : RECIPES.entrySet()) {
                Material item = entry.getKey();
                Material block = entry.getValue();
                int count = 0;
                for (ItemStack is : inv.getContents()) {
                    if (is != null && is.getType() == item) {
                        count += is.getAmount();
                    }
                }
                int blocks = count / 9;
                if (blocks > 0) {
                    inv.remove(item);
                    int remaining = count % 9;
                    if (remaining > 0) {
                        inv.addItem(new ItemStack(item, remaining));
                    }
                    inv.addItem(new ItemStack(block, blocks));
                    changed = true;
                }
            }
            if (changed) {
                domain.send(player, TranslationKey.TOOLKIT_CONDENSED);
            } else {
                domain.send(player, TranslationKey.TOOLKIT_REPAIR_NOTHING);
            }
        });
    }
}
