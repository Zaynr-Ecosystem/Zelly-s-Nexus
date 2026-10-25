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
package dev.zellys.nexus.toolkit.commands.player;

import dev.zellys.nexus.common.translation.TranslationKey;
import dev.zellys.nexus.toolkit.commands.PlayerCommands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class WorkbenchCommand {

    private final PlayerCommands domain;

    public WorkbenchCommand(PlayerCommands domain) {
        this.domain = domain;
    }

    public void register() {
        domain.register("workbench", this::executeWorkbench, (s, a) -> List.of(), false);
        domain.register("enderchest", this::executeEnderchest, (s, a) -> List.of(), false);
        domain.register("disposal", this::executeDisposal, (s, a) -> List.of(), false);
        domain.register("hat", this::executeHat, (s, a) -> List.of(), false);
    }

    public void executeWorkbench(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        player.openWorkbench(null, true);
        domain.send(player, TranslationKey.TOOLKIT_WORKBENCH);
    }

    public void executeEnderchest(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        player.openInventory(player.getEnderChest());
        domain.send(player, TranslationKey.TOOLKIT_ENDERCHEST_OPENED);
    }

    public void executeDisposal(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        player.openInventory(Bukkit.createInventory(null, 54, Component.text(domain.translator().get(TranslationKey.TOOLKIT_DISPOSAL_TITLE))));
        domain.send(player, TranslationKey.TOOLKIT_DISPOSAL);
    }

    public void executeHat(CommandSourceStack source, String[] args) {
        Player player = (Player) source.getSender();
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType() == Material.AIR) {
            return;
        }
        ItemStack helmet = player.getInventory().getHelmet();
        player.getInventory().setHelmet(hand);
        player.getInventory().setItemInMainHand(helmet);
        domain.send(player, TranslationKey.TOOLKIT_HAT_SET);
    }
}
