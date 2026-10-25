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
            return domain.startingWith(java.util.List.of("clear"), args, 0);
        }
        return java.util.List.of();
    }
}
