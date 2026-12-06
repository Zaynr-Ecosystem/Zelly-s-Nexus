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
package dev.zellys.nexus.guide;

import dev.zellys.nexus.ZellysNexus;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;

/** Keeps the guide book in the owner's inventory and offers the guide on a first join. */
public final class GuideListener implements Listener {
    private final ZellysNexus plugin;
    private final GuideService service;

    public GuideListener(ZellysNexus plugin, GuideService service) {
        this.plugin = plugin;
        this.service = service;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPlayedBefore() && service.offerOnFirstJoin()) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) {
                    service.offer(player);
                }
            }, service.offerDelayTicks());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (service.lockBook() && service.isGuideBook(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (service.lockBook() && (service.isGuideBook(event.getPlayer().getInventory().getItemInMainHand())
                || service.isGuideBook(event.getPlayer().getInventory().getItemInOffHand()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!service.lockBook()) {
            return;
        }
        Inventory top = event.getView().getTopInventory();
        if (top.getType() == InventoryType.CRAFTING) {
            return;
        }
        Inventory clicked = event.getClickedInventory();
        boolean inTop = clicked != null && clicked.equals(top);
        boolean bad = false;
        if (inTop) {
            bad = service.isGuideBook(event.getCursor());
            if (event.getWhoClicked() instanceof Player p) {
                if (event.getClick() == ClickType.NUMBER_KEY) {
                    bad |= service.isGuideBook(p.getInventory().getItem(event.getHotbarButton()));
                } else if (event.getClick() == ClickType.SWAP_OFFHAND) {
                    bad |= service.isGuideBook(p.getInventory().getItemInOffHand());
                }
            }
        } else if (event.isShiftClick() && service.isGuideBook(event.getCurrentItem())) {
            bad = true;
        }
        if (bad) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (!service.lockBook() || !service.isGuideBook(event.getOldCursor())) {
            return;
        }
        Inventory top = event.getView().getTopInventory();
        if (top.getType() != InventoryType.CRAFTING && event.getRawSlots().stream().anyMatch(slot -> slot < top.getSize())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(service::isGuideBook);
    }
}
