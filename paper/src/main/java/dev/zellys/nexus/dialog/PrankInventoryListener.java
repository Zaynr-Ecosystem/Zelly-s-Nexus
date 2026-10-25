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
 * You may obtain practical and study permissions as defined in the LICENSE.
 * See LICENSE file at the root of this repository for full terms.
 */
package dev.zellys.nexus.dialog;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public final class PrankInventoryListener implements Listener {

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof PrankInventoryHolder holder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        int slot = event.getRawSlot();
        if (slot == 22) {
            player.closeInventory();
            return;
        }

        String level = switch (slot) {
            case 10 -> "1";
            case 11 -> "2";
            case 12 -> "3";
            case 13 -> "4";
            case 14 -> "5";
            case 15 -> "5.5";
            default -> null;
        };

        if (level != null) {
            player.closeInventory();
            Player target = holder.target();
            if (target != null) {
                player.performCommand("zn prank " + target.getName() + " " + level);
            } else {
                player.performCommand("zn prank " + player.getName() + " " + level);
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof PrankInventoryHolder) {
            event.setCancelled(true);
        }
    }
}
