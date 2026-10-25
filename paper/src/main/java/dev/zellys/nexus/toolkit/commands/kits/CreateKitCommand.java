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
package dev.zellys.nexus.toolkit.commands.kits;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.ToolkitData;
import dev.zellys.nexus.toolkit.commands.DomainCommands;
import dev.zellys.nexus.toolkit.commands.ToolkitCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class CreateKitCommand extends ToolkitCommand {

    public CreateKitCommand(DomainCommands domain, ToolkitData data) {
        super(domain, data, "createkit", false);
    }

    @Override
    protected void run(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        if (args.length < 1) {
            domain.send(player, TranslationKey.TOOLKIT_USAGE_KIT, "createkit");
            return;
        }
        long cooldown = 0L;
        if (args.length >= 2) {
            try {
                cooldown = Long.parseLong(args[1]);
            } catch (NumberFormatException e) {
                domain.send(player, TranslationKey.TOOLKIT_USAGE_KIT, "createkit");
                return;
            }
        }
        List<ItemStack> items = new ArrayList<>();
        for (ItemStack stack : player.getInventory().getContents()) {
            if (stack != null && !stack.getType().isAir()) {
                items.add(stack.clone());
            }
        }
        data.kits.put(args[0].toLowerCase(), new ToolkitData.Kit(args[0], cooldown, items.toArray(new ItemStack[0]), new ConcurrentHashMap<>()));
        data.saveKits();
        domain.send(player, TranslationKey.TOOLKIT_KIT_CREATED, args[0]);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length == 2) {
            return domain.startingWith(List.of("0", "60", "300", "3600", "86400"), args, 1);
        }
        return List.of();
    }
}
