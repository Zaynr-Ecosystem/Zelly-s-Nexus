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
import java.util.Arrays;
import java.util.Collection;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class ItemCommand extends ToolkitCommand {

    public ItemCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "item", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_TARGET, "item <material> [amount]");
            return;
        }
        Material mat = Material.matchMaterial(args[0]);
        if (mat == null) {
            domain.send(player, TranslationKey.TOOLKIT_INVALID_MATERIAL, args[0]);
            return;
        }
        int amount = 1;
        if (args.length >= 2) {
            try {
                amount = Math.max(1, Integer.parseInt(args[1]));
            } catch (NumberFormatException ignored) {}
        }
        final int finalAmount = amount;
        domain.runOnOwner(player, () -> {
            player.getInventory().addItem(new ItemStack(mat, finalAmount));
            domain.send(player, TranslationKey.TOOLKIT_ITEM_GIVEN, mat.name(), finalAmount);
        });
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length == 1) {
            return domain.startingWith(Arrays.stream(Material.values()).map(Enum::name).toList(), args, 0);
        }
        return java.util.List.of("1", "16", "64");
    }
}
