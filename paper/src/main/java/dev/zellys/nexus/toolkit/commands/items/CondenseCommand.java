/*
 * Copyright (c) 2026 Zar
 *
 * This file is part of Zelly's Nexus <https://github.com/Zaynr-Ecosystem/Zelly-s-Nexus>.
 *
 * Zelly's Nexus is licensed under the PolyForm Noncommercial License 1.0.0,
 * plus this project's additional terms. Both are included in full in the
 * LICENSE file at the root of this repository.
 *
 * You may view, study, and modify this file for any noncommercial purpose.
 * You may not use it, or any modified version of it, for commercial purposes,
 * in a closed-source product, or for passive monetization. See LICENSE for
 * the complete terms, including the rules on forks and independent projects.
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
