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
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public final class HatCommand extends ToolkitCommand {

    public HatCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "hat", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        domain.runOnOwner(player, () -> {
            PlayerInventory inv = player.getInventory();
            ItemStack hand = inv.getItemInMainHand();
            ItemStack helmet = inv.getHelmet();
            if (hand.getType() == Material.AIR) {
                domain.send(player, TranslationKey.TOOLKIT_REPAIR_NOTHING);
                return;
            }
            inv.setHelmet(hand);
            inv.setItemInMainHand(helmet != null ? helmet : new ItemStack(Material.AIR));
            domain.send(player, TranslationKey.TOOLKIT_HAT_SET);
        });
    }
}
