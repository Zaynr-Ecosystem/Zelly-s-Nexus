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
